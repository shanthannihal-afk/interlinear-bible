"""What the Bible records of land, wells, miracles and houses: where, when, which verses. The words are in words-LANG.json.

place: a place of the maps (data-pipeline/content/atlas/places.json); at: latitude, longitude where the maps have no such place;
neither: the Bible does not name the place. sure: 'known', 'tradition' or 'about' (approximate), shown beside where it is today.
plan: length and width in metres of what is drawn to scale; depth: metres. All sources are named in SOURCES.

  machpelah: the wall round the cave, 197 by 110 feet (Encyclopedia of the Bible, "Machpelah"); six feet thick (Wikipedia; BAR)
  shekel: about 11.4 g (weights of the time of the kings, 11.33-11.5 g); talent: 3,000 shekels (Exod 38:25-26), about 34 kg"""
S=dict(
 machpelah=('https://classic.biblegateway.com/resources/encyclopedia-of-the-bible/Machpelah','https://en.wikipedia.org/wiki/Cave_of_the_Patriarchs'),
 shekel=('https://www.timesofisrael.com/straight-from-the-bible-tiny-first-temple-stone-weight-unearthed-in-jerusalem/',),
 samaria=('https://en.wikipedia.org/wiki/Samaria_(ancient_city)',),
 jacob=('https://en.wikipedia.org/wiki/Jacob%27s_Well',), beersheba=('https://moses.creighton.edu/vr/Beersheba/txt/well.html','https://www.bibleplaces.com/beersheba/'),
 bahurim=('https://en.wikipedia.org/wiki/Bahurim',),
 peter=('https://www.biblicalarchaeology.org/daily/biblical-sites-places/biblical-archaeology-sites/the-house-of-peter-the-home-of-jesus-in-capernaum/','https://en.wikipedia.org/wiki/Capernaum'),
 galilee=('https://en.wikipedia.org/wiki/Sea_of_Galilee',),
 emmaus=('https://en.wikipedia.org/wiki/Emmaus',), upper=('https://en.wikipedia.org/wiki/Cenacle',), caiaphas=('https://en.wikipedia.org/wiki/Church_of_Saint_Peter_in_Gallicantu',),
 cana=('https://en.wikipedia.org/wiki/Cana',), akeldama=('https://en.wikipedia.org/wiki/Akeldama',))
r=lambda group,era,place=None,refs=(),sure='known',src='',at=None,**k: dict(group=group,era=era,place=place,at=at,sure=sure,refs=list(refs),sources=[u for n in src.split() for u in S[n]],**k)
LAND=dict(
 machpelah=r('land','patriarchs','machpelah',['1.23.3-20','1.25.9-10','1.49.29-32','1.50.13'],'tradition','machpelah shekel',plan=[60,34]),
 shechem=r('land','patriarchs','shechem',['1.33.18-20','6.24.32','44.7.15-16']),
 egypt=r('land','patriarchs','memphis',['1.47.13-26']),
 boaz=r('land','judges','bethlehem',['8.4.1-10','3.25.25']),
 araunah=r('land','kingdom','moriah',['10.24.18-25','13.21.18-28','14.3.1'],'known','shekel'),
 samaria=r('land','divided','samaria',['11.16.23-24','12.17.6'],'known','samaria shekel',plan=[55,40]),
 naboth=r('land','divided','jezreel',['11.21.1-19','3.25.23']),
 anathoth=r('land','divided','anathoth',['24.32.6-15','24.32.42-44'],'known','shekel'),
 akeldama=r('land','jesus','akeldama',['40.27.3-10','44.1.18-19'],'tradition','akeldama'),
 hagar=r('wells','patriarchs','beer-lahai-roi',['1.16.6-14','1.24.62','1.25.11'],'about'),
 beersheba=r('wells','patriarchs','beersheba',['1.21.22-34','1.26.23-33'],'known','beersheba',depth=69),
 haran=r('wells','patriarchs','haran',['1.24.10-27','1.29.1-12'],'known'),
 rehoboth=r('wells','patriarchs','rehoboth',['1.26.15-22'],'about'),
 jacob=r('wells','jesus','jacobs-well',['43.4.4-15'],'tradition','jacob',depth=41),
 midian=r('wells','exodus',None,['2.2.15-21'],'about','',at=[28.48,35.0]),
 beer=r('wells','exodus',None,['4.21.16-18'],'about'),
 david=r('wells','kingdom','bethlehem',['10.23.14-17','13.11.16-19']),
 bahurim=r('wells','kingdom',None,['10.17.15-21'],'about','bahurim',at=[31.795,35.262]),
)
m=lambda group,place,sure,items,src='',at=None: dict(group=group,era='jesus',place=place,at=at,sure=sure,refs=[],sources=[u for n in src.split() for u in S[n]],items=items)
MIRACLES=dict(
 cana=m('galilee','cana','about',dict(wine=['43.2.1-11'],official=['43.4.46-54']),'cana'),
 capernaum=m('galilee','capernaum','known',dict(spirit=['41.1.21-28','42.4.31-37'],mother=['40.8.14-15','41.1.29-31','42.4.38-39'],evening=['40.8.16-17','41.1.32-34','42.4.40-41'],roof=['40.9.1-8','41.2.1-12','42.5.17-26'],
   centurion=['40.8.5-13','42.7.1-10'],coin=['40.17.24-27'])),
 lake=m('galilee',None,'known',dict(catch=['42.5.1-11'],storm=['40.8.23-27','41.4.35-41','42.8.22-25'],walk=['40.14.22-33','41.6.45-52','43.6.16-21'],hem=['40.9.20-22','41.5.25-34','42.8.43-48'],jairus=['40.9.18-26','41.5.21-43','42.8.40-56'],morning=['43.21.1-14']),'galilee',at=[32.82,35.59]),
 gergesa=m('galilee','gergesa','tradition',dict(legion=['40.8.28-34','41.5.1-20','42.8.26-39'])),
 bethsaida=m('galilee','bethsaida','about',dict(five=['40.14.13-21','41.6.30-44','42.9.10-17','43.6.1-14'],village=['41.8.22-26'])),
 gennesaret=m('galilee','ginosar','known',dict(touch=['40.14.34-36','41.6.53-56'])),
 nain=m('galilee','nain','known',dict(widow=['42.7.11-17'])),
 unnamed=m('galilee',None,'about',dict(leper=['40.8.1-4','41.1.40-45','42.5.12-16'],blindmute=['40.12.22-23','42.11.14'],bent=['42.13.10-17'],swollen=['42.14.1-6'],blind=['40.9.27-31'],mute=['40.9.32-34'],hand=['40.12.9-14','41.3.1-6','42.6.6-11'])),
 tyre=m('beyond','tyre','about',dict(daughter=['40.15.21-28','41.7.24-30'])),
 decapolis=m('beyond',None,'about',dict(deaf=['41.7.31-37'],four=['40.15.29-39','41.8.1-10']),at=[32.75,35.67]),
 mountain=m('beyond',None,'about',dict(boy=['40.17.14-20','41.9.14-29','42.9.37-43'])),
 lepers=m('judea',None,'about',dict(ten=['42.17.11-19']),at=[32.48,35.40]),
 jericho=m('judea','jericho','known',dict(bartimaeus=['40.20.29-34','41.10.46-52','42.18.35-43'])),
 bethany=m('judea','bethany','known',dict(lazarus=['43.11.1-44'],fig=['40.21.18-22','41.11.12-14','41.11.20-24'])),
 bethesda=m('judea','bethesda','known',dict(lame=['43.5.1-15'])),
 siloam=m('judea','siloam','known',dict(born=['43.9.1-12'])),
 temple=m('judea','moriah','known',dict(court=['40.21.14'])),
 gethsemane=m('judea','gethsemane','tradition',dict(ear=['42.22.49-51','43.18.10'])),
 tomb=m('judea','golgotha','tradition',dict(risen=['40.28.1-10','41.16.1-8','42.24.1-12','43.20.1-18'])),
)
HOUSES=dict(
 star=r('child','jesus','bethlehem',['40.2.9-12']),
 nazareth=r('child','jesus','nazareth',['40.2.23','42.2.39-52','42.4.16','41.6.3']),
 peter=r('galilee','jesus','capernaum',['41.1.29-34','41.2.1-4','42.4.38-39'],'tradition','peter',plan=[7.5,7.5]),
 levi=r('galilee','jesus','capernaum',['41.2.14-17','42.5.27-32','40.9.9-13']),
 jairus=r('galilee','jesus','capernaum',['41.5.35-43','42.8.49-56'],'about'),
 pharisees=r('galilee','jesus',None,['42.7.36-50','42.11.37-41','42.14.1-24'],'about'),
 tyre=r('galilee','jesus','tyre',['41.7.24-30'],'about'),
 martha=r('judea','jesus','bethany',['42.10.38-42','43.11.1']),
 leper=r('judea','jesus','bethany',['40.26.6-13','41.14.3-9']),
 zacchaeus=r('judea','jesus','jericho',['42.19.1-10']),
 upper=r('jerusalem','jesus',None,['41.14.12-26','42.22.7-20'],'tradition','upper',at=[31.7717,35.2290]),
 caiaphas=r('jerusalem','jesus',None,['40.26.57-68','42.22.54-65'],'tradition','caiaphas',at=[31.7713,35.2317]),
 emmaus=r('jerusalem','jesus',None,['42.24.13-35'],'about','emmaus',at=[31.84,35.137]),
 doors=r('jerusalem','jesus','jerusalem',['43.20.19-29','42.24.36-43'],'about'),
)
GROUPS=dict(land=['land','wells'],miracles=['galilee','beyond','judea'],houses=['child','galilee','judea','jerusalem'])
TOPICS=dict(land=LAND,miracles=MIRACLES,houses=HOUSES)
