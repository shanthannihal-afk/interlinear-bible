# The words of the fruit of the Spirit and of the fig trees, in English and Telugu; as in words5.py. Run by words.py. The names on them are in names.py.
W={}
def add(key,group,original,yaw,pitch,refs,steps,sources,en,te,**more):
    F=('name','short','measure','about','unsure','steps'); W[key]=(dict(group=group,original=original,yaw=yaw,pitch=pitch,refs=refs,steps=steps,sources=sources,marks=True,**more),dict(zip(F,en,strict=True)),dict(zip(F,te,strict=True)))
G=['ἀγάπη, agapē','χαρά, chara','εἰρήνη, eirēnē','μακροθυμία, makrothymia','χρηστότης, chrēstotēs','ἀγαθωσύνη, agathōsynē','πίστις, pistis','πραΰτης, praytēs','ἐγκράτεια, enkrateia']
nine=lambda first,words:[first]+[f'{w}: {g}.' for w,g in zip(words,G,strict=True)]
add('fruit','jesus','καρπός · karpos',8,4,['48.5.22-23','43.15.1-8'],[['43.15.5']]+[['48.5.22']]*7+[['48.5.23']]*2,['Galatians 5:22–23; John 15:1–8'],
 ('The fruit of the Spirit','Nine words of Paul, on the vine and the branches of which Jesus spoke','Nine bunches on one vine, 1.7 m high',
  'Paul wrote to the churches of Galatia: “But the fruit of the Spirit is love, joy, peace, patience, kindness, goodness, faithfulness, gentleness, and self-control. Against such things there is no law.” Jesus said: “I am the vine and you are the branches. The one who remains in Me, and I in him, will bear much fruit.”',
  'Paul does not name a plant. We show his nine words as bunches of grapes, because Jesus spoke of the vine and its branches.',
  nine('The vine and its branches.',['Love','Joy','Peace','Patience','Kindness','Goodness','Faithfulness','Gentleness','Self-control'])),
 ('ఆత్మ ఫలం','పౌలు చెప్పిన తొమ్మిది మాటలు, యేసు చెప్పిన ద్రాక్ష తీగ, కొమ్మల మీద','ఒకే ద్రాక్ష తీగ మీద తొమ్మిది గుత్తులు, 1.7 మీ. ఎత్తు',
  'పౌలు గలతీయ సంఘాలకు ఇలా రాశాడు: “అయితే ఆత్మఫలం ఏదంటే ప్రేమ, ఆనందం, శాంతి సమాధానాలు, సహనం, కనికరం, మంచితనం, విశ్వాసం, సాత్వికం, ఆశానిగ్రహం. అలాంటి వాటికి వ్యతిరేకంగా ఏ చట్టమూ లేదు.” యేసు ఇలా అన్నాడు: “నేను ద్రాక్ష తీగ, మీరు కొమ్మలు. నాలో ఎవరు ఉంటారో, నేను ఎవరిలో ఉంటానో, ఆ వ్యక్తి అధికంగా ఫలిస్తాడు.”',
  'పౌలు ఏ మొక్క పేరూ చెప్పలేదు. యేసు ద్రాక్ష తీగ గురించి, దాని కొమ్మల గురించి చెప్పాడు కాబట్టి ఈ తొమ్మిది మాటలను ద్రాక్ష గుత్తులుగా చూపిస్తున్నాం.',
  nine('ద్రాక్ష తీగ, దాని కొమ్మలు.',['ప్రేమ','ఆనందం','శాంతి సమాధానాలు','సహనం','కనికరం','మంచితనం','విశ్వాసం','సాత్వికం','ఆశానిగ్రహం'])),zoom=1.28)
add('figtree','jesus','תְּאֵנָה · te’enah',8,31,['41.11.12-14','41.11.20-25','40.21.18-22','40.24.32','22.2.11-13'],[['22.2.11'],['22.2.11-13','40.24.32'],['23.28.4','28.9.10','33.7.1'],['9.25.18'],['41.11.12-14','40.21.18-19'],['41.11.20-25']],
 ['Mark 11:12–25; Matthew 21:18–22','E. W. G. Masterman, “Fig, Fig-Tree”, International Standard Bible Encyclopaedia, 1915'],
 ('The fig tree and its seasons','From bare winter branches to ripe figs, and the tree with only leaves','Six small trees, 70 cm high; the leaves and figs in their real size',
  'It was near Passover, and Jesus was hungry. He saw in the distance a fig tree in leaf and found nothing on it except leaves, since it was not the season for figs. At that time of year a fig tree that will bear has small green figs already, together with its first leaves. Some of them ripen in June; the main crop is ripe in August and September. This tree had none. Jesus said that no one would ever eat of its fruit again, and the next morning it was withered from its roots. Then He spoke of faith in God, of prayer and of forgiving.',
  'The Bible does not tell the size of the tree that Jesus saw.',
  ['Winter: the tree is bare.','Around Passover: the first leaves, and small green figs.','June: the early figs are ripe.','August and September: the main crop.','The fig tree on the way from Bethany, near Passover: nothing except leaves.','The next morning: withered from its roots.']),
 ('అంజూరు చెట్టు, దాని కాలాలు','చలికాలపు మోడు కొమ్మల నుండి పండిన అంజూరాల వరకు, ఆకులు మాత్రమే ఉన్న చెట్టు','70 సెం.మీ. ఎత్తున్న ఆరు చిన్న చెట్లు; ఆకులు, పండ్లు అసలు పరిమాణంలో',
  'పస్కా పండుగ దగ్గర పడింది, యేసుకు ఆకలి వేసింది. దూరం నుండి ఆకులున్న అంజూరు చెట్టును చూశాడు. అది పండ్లు కాసే కాలం కానందువల్ల ఆయనకు ఆకులు తప్ప ఏమీ కనిపించలేదు. ఆ సమయానికి, కాపు కాయబోయే అంజూరు చెట్టుకు మొదటి ఆకులతో పాటు చిన్న పచ్చి కాయలు అప్పటికే ఉంటాయి. వాటిలో కొన్ని జూన్‌లో పండుతాయి; ముఖ్యమైన కాపు ఆగస్టు, సెప్టెంబరులో పండుతుంది. ఈ చెట్టుకు ఒక్క కాయ కూడా లేదు. ఇక ఎవరూ దాని పండ్లు తినరని యేసు చెప్పాడు. మరుసటి ఉదయం అది వేళ్లతో సహా ఎండిపోయి ఉంది. అప్పుడు ఆయన దేవునిపై విశ్వాసం గురించి, ప్రార్థన గురించి, క్షమించడం గురించి చెప్పాడు.',
  'యేసు చూసిన చెట్టు ఎంత పెద్దదో బైబిలు చెప్పదు.',
  ['చలికాలం: చెట్టు మోడుగా ఉంది.','పస్కా సమయం: మొదటి ఆకులు, చిన్న పచ్చి కాయలు.','జూన్: తొలి అంజూరాలు పండాయి.','ఆగస్టు, సెప్టెంబరు: ముఖ్యమైన కాపు.','బేతనియ నుండి వచ్చే దారిలో అంజూరు చెట్టు, పస్కాకు ముందు: ఆకులు తప్ప ఏమీ లేవు.','మరుసటి ఉదయం: వేళ్లతో సహా ఎండిపోయింది.']),zoom=1.3)
