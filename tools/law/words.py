"""The Ten Commandments of the section "The Commandments": where they stand, and a short name for each in the
five languages of the app. All other words of the page come from the reader's own Bible.

REFS[n] = (kind, the command in Exodus, in Deuteronomy, elsewhere in the Bible, in the New Testament).
"""

# The two that Jesus named, and where he did so.
GREATEST = ["5.6.5", "3.19.18", "40.22.37-40"]
# The words shown above the ten.
TEN_INTRO = ["2.31.18"]

REFS = [
    ("-", "2.20.2-3", "5.5.6-7", ["5.6.12-14"], ["40.4.10"]),
    ("-", "2.20.4-6", "5.5.8-10", ["5.4.12", "5.4.15-18", "5.29.16-17"], ["43.4.23-24"]),
    ("-", "2.20.7", "5.5.11", ["3.19.12", "3.22.32"], ["40.5.33-37"]),
    ("+", "2.20.8-11", "5.5.12-15", ["1.2.2-3"], ["41.2.27-28"]),
    ("+", "2.20.12", "5.5.16", ["3.19.3"], ["40.15.4-6", "49.6.1-3"]),
    ("-", "2.20.13", "5.5.17", ["1.9.5-6"], ["40.5.21-22"]),
    ("-", "2.20.14", "5.5.18", ["1.2.24"], ["40.5.27-28"]),
    ("-", "2.20.15", "5.5.19", ["2.22.1-4"], ["49.4.28"]),
    ("-", "2.20.16", "5.5.20", ["5.19.16-19"], ["49.4.25"]),
    ("-", "2.20.17", "5.5.21", ["33.2.1-2"], ["42.12.15"]),
]

TEN = {
    "en": [
        "Have no other gods",
        "Make no idols",
        "Do not misuse God's name",
        "Keep the Sabbath day holy",
        "Honour your father and your mother",
        "Do not murder",
        "Do not commit adultery",
        "Do not steal",
        "Do not give false testimony",
        "Do not covet",
    ],
    "te": [
        "వేరే దేవుళ్ళను పెట్టుకోవద్దు",
        "విగ్రహాలు చేసుకోవద్దు",
        "దేవుని పేరును వ్యర్థంగా వాడవద్దు",
        "విశ్రాంతి దినాన్ని పవిత్రంగా ఆచరించండి",
        "మీ తండ్రిని, తల్లిని గౌరవించండి",
        "హత్య చేయవద్దు",
        "వ్యభిచారం చేయవద్దు",
        "దొంగతనం చేయవద్దు",
        "అబద్ధ సాక్ష్యం చెప్పవద్దు",
        "ఇతరులది ఆశించవద్దు",
    ],
    "hi": [
        "दूसरे देवताओं को न मानना",
        "कोई मूर्ति न बनाना",
        "परमेश्वर का नाम व्यर्थ न लेना",
        "विश्रामदिन को पवित्र मानना",
        "अपने पिता और अपनी माता का आदर करना",
        "खून न करना",
        "व्यभिचार न करना",
        "चोरी न करना",
        "झूठी साक्षी न देना",
        "लालच न करना",
    ],
    "ta": [
        "வேறே தெய்வங்கள் வேண்டாம்",
        "சிலைகளைச் செய்யாதீர்கள்",
        "தேவனுடைய நாமத்தை வீணாகப் பயன்படுத்தாதீர்கள்",
        "ஓய்வுநாளைப் பரிசுத்தமாக அனுசரியுங்கள்",
        "உங்கள் தகப்பனையும் தாயையும் மதியுங்கள்",
        "கொலை செய்யாதீர்கள்",
        "விபசாரம் செய்யாதீர்கள்",
        "களவு செய்யாதீர்கள்",
        "பொய்ச்சாட்சி சொல்லாதீர்கள்",
        "பிறனுடையதின்மேல் ஆசைப்படாதீர்கள்",
    ],
    "es": [
        "No tengas otros dioses",
        "No hagas ídolos",
        "No uses en vano el nombre de Dios",
        "Santifica el día de reposo",
        "Honra a tu padre y a tu madre",
        "No mates",
        "No cometas adulterio",
        "No robes",
        "No des falso testimonio",
        "No codicies",
    ],
}

INTRO = {
    "en": "What God told Israel to do and not to do, in the five books of Moses.",
    "te": "ఇశ్రాయేలు ఏం చేయాలో, ఏం చేయకూడదో దేవుడు చెప్పినవి, మోషే రాసిన అయిదు పుస్తకాల నుండి.",
    "hi": "मूसा की पाँच पुस्तकों से: परमेश्वर ने इस्राएल को क्या करने और क्या न करने को कहा।",
    "ta": "இஸ்ரவேலர் எதைச் செய்யவேண்டும், எதைச் செய்யக்கூடாது என்று தேவன் சொன்னவை, மோசேயின் ஐந்து புத்தகங்களிலிருந்து.",
    "es": "Lo que Dios mandó a Israel hacer y no hacer, en los cinco libros de Moisés.",
}
