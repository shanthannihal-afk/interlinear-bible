"""Sarvam-Translate (Sarvam AI with AI4Bharat; 4B, GPL-3.0) on this computer, in 4 bits so that it fits a 6 GB card.

    from sarvam import Sarvam
    Sarvam().translate("bn", ["In the beginning …", …])

The model is not part of the repository: SARVAM_DIR names its folder
(huggingface.co/sarvamai/sarvam-translate), by default D:/work/models/sarvam-translate.
"""
import os

MODEL_DIR = os.environ.get("SARVAM_DIR", "D:/work/models/sarvam-translate")
NAMES = {
    "te": "Telugu", "hi": "Hindi", "ta": "Tamil", "bn": "Bengali", "mr": "Marathi", "gu": "Gujarati", "kn": "Kannada",
    "or": "Odia", "ml": "Malayalam", "pa": "Punjabi", "as": "Assamese", "ur": "Urdu",
}

CUT = "\0"  # stands at the end of an answer that was not finished


class Sarvam:
    def __init__(self, budget=12500):
        import torch
        from transformers import AutoTokenizer, BitsAndBytesConfig, Gemma3ForCausalLM, Gemma3TextConfig
        import json

        self.torch = torch
        self.budget = budget  # tokens (texts x longest text, read and written) that fit in 6 GB of graphics memory together
        self.tok = AutoTokenizer.from_pretrained(MODEL_DIR, padding_side="left")
        config = json.load(open(f"{MODEL_DIR}/config.json", encoding="utf-8"))["text_config"]
        self.model = Gemma3ForCausalLM.from_pretrained(
            MODEL_DIR, config=Gemma3TextConfig(**config), device_map={"": 0}, dtype=torch.bfloat16, attn_implementation="sdpa",
            quantization_config=BitsAndBytesConfig(
                load_in_4bit=True, bnb_4bit_quant_type="nf4", bnb_4bit_use_double_quant=True, bnb_4bit_compute_dtype=torch.bfloat16),
        ).eval()

    def translate(self, lang, texts, progress=None, sample=0):
        """The translations, in the order of [texts]. Always the likeliest words, so the same text comes out the same;
        with [sample] (1, 2, …) other wordings are tried, for texts that did not come back right."""
        self.sample = sample
        self.torch.manual_seed(sample)
        ask = [self.tok.apply_chat_template(
            [{"role": "system", "content": f"Translate the text below to {NAMES[lang]}."}, {"role": "user", "content": t}],
            tokenize=False, add_generation_prompt=True) for t in texts]
        size = [len(x) for x in self.tok(ask, add_special_tokens=False)["input_ids"]]
        own = [len(x) for x in self.tok(list(texts), add_special_tokens=False)["input_ids"]]
        order = sorted(range(len(texts)), key=lambda i: size[i])
        out, batch = [None] * len(texts), []

        def room(i):  # what one text usually takes: itself and an answer of about twice its length
            return size[i] + min(1024, 16 + int(2.2 * own[i]))

        def flush():
            if not batch:
                return
            for i, t in zip(batch, self._batch([ask[i] for i in batch], max(min(1200, 24 + int(3.2 * own[i])) for i in batch))):
                out[i] = t.replace("র", "ৰ") if lang == "as" else t  # the Assamese r, where the model wrote the Bengali one
            if progress:
                progress(batch, out)
            batch.clear()

        for i in order:
            if batch and (len(batch) >= 96 or (len(batch) + 1) * room(i) > self.budget):
                flush()
            batch.append(i)
        flush()
        return out

    def _batch(self, ask, new):
        try:
            x = self.tok(ask, return_tensors="pt", padding=True, add_special_tokens=False).to("cuda")
            with self.torch.inference_mode():
                how = {"do_sample": True, "temperature": 0.6, "top_p": 0.9, "top_k": None} if self.sample else {"do_sample": False, "top_k": None, "top_p": None}
                y = self.model.generate(**x, max_new_tokens=new, cache_implementation="dynamic", **how)
            y = y[:, x["input_ids"].shape[1]:].cpu()
            ended = ((y == 106) | (y == 1)).any(1).tolist()  # <end_of_turn>, <eos>: an answer without one was cut off
            return [t.strip() + ("" if e else CUT) for t, e in zip(self.tok.batch_decode(y, skip_special_tokens=True), ended)]
        except self.torch.OutOfMemoryError:
            if len(ask) == 1:
                raise
            self.torch.cuda.empty_cache()
            half = len(ask) // 2
            return self._batch(ask[:half], new) + self._batch(ask[half:], new)
