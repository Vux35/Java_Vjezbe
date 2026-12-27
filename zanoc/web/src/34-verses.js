// ---- the words of the lullaby ---------------------------------------------------------------------------

/**
 * Four lines of eight syllables to a verse, broken in the middle: the measure most songs
 * around here have always had. The syllables are kept apart because somebody has to sing them;
 * an underscore joins a word without a vowel of its own to the next one.
 */
const VERSES = {
  cow: {
    about: 'the cow', made: 'The first verse. It was sung to a cow, to keep her lying down, and to a baby, who was lying next to her.',
    sung: ['Le-zi kra-vo | le-zi ša-ro', 'sa-mo no-ćas | sa-mo ma-lo', 'su-tra će-mo | da-lje po-ći', 'sa-mo no-ćas | da za-no-ći'],
    said: ['Lezi, kravo, lezi, šaro,', 'samo noćas, samo malo,', 'sutra ćemo dalje poći,', 'samo noćas da zanoći.'],
    means: ['Lie down, cow, lie down, my dapple,', 'just for tonight, just for a little.', 'Tomorrow we are going further.', 'This is only for the night.'],
  },
  road: {
    about: 'the road', made: 'The second half of what was sung on the first evening.',
    sung: ['Dug je pu-tić | u-zak pu-tić', 'na pu-ti-ću | ni-gdje ni-kog', 'mje-sec i-de | i on ho-da', 'sa-mo no-ćas | ne-ka sta-ne'],
    said: ['Dug je putić, uzak putić,', 'na putiću nigdje nikog,', 'mjesec ide, i on hoda,', 'samo noćas neka stane.'],
    means: ['The road is long, the road is narrow,', 'and on the road is nobody.', 'The moon is walking, it walks too.', 'Just for tonight, let it stand still.'],
  },
  sun: {
    about: 'the sun behind the mountain', made: 'Made in the first November, when the sun went behind Mrkuša and stayed there.',
    sung: ['Sun-ce spa-va | i-za br-da', 'po-kri-lo se | mr-kim gu-njem', 'kad se na-spi | kroz pro-zor-če', 'do-će da te | po-mi-lu-je'],
    said: ['Sunce spava iza brda,', 'pokrilo se mrkim gunjem,', 'kad se naspi, kroz prozorče', 'doće da te pomiluje.'],
    means: ['The sun is asleep behind the hill,', 'it has pulled the dark rug over.', 'When it has slept, through the little window', 'it will come and stroke your face.'],
  },
  snow: {
    about: 'the snow', made: 'About the kind of snow after which nobody comes and nobody goes.',
    sung: ['Pa-da pa-da | snijeg i pa-da', 'po-kri-o je | sve pu-to-ve', 'ni-ko ne-će | no-ćas do-ći', 'ni-ko ne-će | ni o-ti-ći'],
    said: ['Pada, pada snijeg i pada,', 'pokrio je sve putove,', 'niko neće noćas doći,', 'niko neće ni otići.'],
    means: ['Snow is falling, falling, falling,', 'it has covered all the roads.', 'Nobody is coming tonight', 'and nobody is leaving.'],
  },
  wolf: {
    about: 'the wolf', made: 'Sung to a child, but addressed to a wolf.',
    sung: ['Vu-če vu-če | i-di do-ma', 'i te-be je | maj-ka zva-la', 'ov-dje ne-ma | ni-šta tvo-je', 'sa-mo dije-te | ko-je spa-va'],
    said: ['Vuče, vuče, idi doma,', 'i tebe je majka zvala,', 'ovdje nema ništa tvoje,', 'samo dijete koje spava.'],
    means: ['Wolf, wolf, you go home now,', 'your mother has been calling too.', 'There is nothing here that is yours,', 'only a child who is asleep.'],
  },
  lamp: {
    about: 'the lamp', made: 'About the light in the window.',
    sung: ['Go-ri ži-žak | na pro-zo-ru', 'ko god i-de | nek ga vi-di', 'ko god do-đe | do-bro do-šo', 'a ko spa-va | ne-ka spa-va'],
    said: ['Gori žižak na prozoru,', 'ko god ide, nek ga vidi,', 'ko god dođe, dobro došo,', 'a ko spava, neka spava.'],
    means: ['A light is burning in the window.', 'Whoever walks, may he see it.', 'Whoever comes is welcome here,', 'and whoever sleeps, let him sleep.'],
  },
  war: {
    about: 'the one who was called away', made: 'Nobody sings this one with the door open.',
    sung: ['O-ti-ša-o | ni-je do-šo', 'vra-ta nije-su | za-klju-ča-na', 'na sto-lu mu | ka-ši-ka je', 'a čor-ba se | još ne hla-di'],
    said: ['Otišao, nije došo,', 'vrata nijesu zaključana,', 'na stolu mu kašika je,', 'a čorba se još ne hladi.'],
    means: ['He went away and has not come.', 'The door has not been locked.', 'His spoon is lying on the table,', 'and the soup has not gone cold.'],
  },
  ship: {
    about: 'the ship', made: 'Made by somebody who had never seen the sea, for a child whose father had.',
    sung: ['Po vo-di se | ku-ća lju-lja', 'u njoj ta-ta | ze-mlju tra-ži', 'kad je na-đe | po-sla-će nam', 'jed-nu ša-ku | da vi-di-mo'],
    said: ['Po vodi se kuća ljulja,', 'u njoj tata zemlju traži,', 'kad je nađe, poslaće nam', 'jednu šaku da vidimo.'],
    means: ['A house is rocking on the water,', 'father is in it, looking for land.', 'When he finds some, he will send us', 'one handful, so that we can see.'],
  },
  bus: {
    about: 'the morning bus', made: 'The last verse for a long time that was about somebody leaving.',
    sung: ['A-u-to-bus | u pet de-set', 'od-ve-šće te | vra-ti-će te', 'ta-mo kar-ta | ov-dje kar-ta', 'o-va-mo je | jef-ti-ni-je'],
    said: ['Autobus u pet deset', 'odvešće te, vratiće te,', 'tamo karta, ovdje karta,', 'ovamo je jeftinije.'],
    means: ['The bus that goes at ten past five', 'will take you there, will bring you back.', 'A ticket there, a ticket here:', 'the one to here is cheaper.'],
  },
  bread: {
    about: 'the bread', made: 'For mornings, and for years when there was flour.',
    sung: ['Hljeb se di-že | i-spod kr-pe', 'ti se di-ži | i-spod gu-nja', 'ko se di-gne | pri-je zo-re', 'to-me pr-va | vru-ća ko-ra'],
    said: ['Hljeb se diže ispod krpe,', 'ti se diži ispod gunja,', 'ko se digne prije zore,', 'tome prva vruća kora.'],
    means: ['The bread is rising under its cloth,', 'you rise too, under your blanket.', 'Whoever is up before the dawn', 'will have the first hot crust.'],
  },
  water: {
    about: 'the water', made: 'Whoever sang this one held the child a little tighter.',
    sung: ['Vo-da no-si | vo-da vra-ća', 'ni-je što je | od-ni-je-la', 'no-si li-šće | no-si ka-men', 'te-be ne-će | ja te dr-žim'],
    said: ['Voda nosi, voda vraća,', 'nije što je odnijela,', 'nosi lišće, nosi kamen,', 'tebe neće, ja te držim.'],
    means: ['The water takes, the water brings,', 'though never what it took away.', 'It carries leaves, it carries stones.', 'It won\'t have you. I am holding on.'],
  },
  fire: {
    about: 'the fire', made: 'Made in a neighbour\'s house, after their own had burned.',
    sung: ['Va-tra je-la | pa za-spa-la', 'ne bu-di je | nek se na-spi', 'po-je-la nam | krov i gre-du', 'o-sta-vi-la | ne-bo cije-lo'],
    said: ['Vatra jela, pa zaspala,', 'ne budi je, nek se naspi,', 'pojela nam krov i gredu,', 'ostavila nebo cijelo.'],
    means: ['The fire has eaten and gone to sleep.', 'Don\'t wake it, let it sleep it off.', 'It ate the roof, it ate the beam,', 'and left us the whole of the sky.'],
  },
  bell: {
    about: 'the bell', made: 'The bell asks and the hill answers. Children were told that this was a conversation.',
    sung: ['Zvo-no ka-že | ko je ko je', 'a br-do mu | ka-že ja sam', 'ta-ko sva-ko | ve-če pi-ta', 'sva-ko ve-če | i-sto ču-je'],
    said: ['Zvono kaže: ko je, ko je,', 'a brdo mu kaže: ja sam,', 'tako svako veče pita,', 'svako veče isto čuje.'],
    means: ['The bell is saying: who is it, who is it?', 'The hill replies to it: it\'s me.', 'Every evening it asks the same,', 'and every evening hears the same.'],
  },
  walnut: {
    about: 'the walnut', made: 'About planting.',
    sung: ['Ko o-ra-hu | hlad do-če-ka', 'taj ga ni-je | po-sa-di-o', 'spa-vaj ra-ste | i bez te-be', 'spa-vaj ra-ste | i za te-be'],
    said: ['Ko orahu hlad dočeka,', 'taj ga nije posadio,', 'spavaj, raste i bez tebe,', 'spavaj, raste i za tebe.'],
    means: ['Whoever sits in the walnut\'s shade', 'is never the one who planted it.', 'Sleep, it is growing without you.', 'Sleep, it is growing for you too.'],
  },
  star: {
    about: 'the star with hair', made: 'Made under a comet.',
    sung: ['Zvije-zda ko-su | ra-spu-sti-la', 'če-šlja je na | na-šem br-du', 'ne pi-taj je | kud je po-šla', 'ne pi-ta ni | o-na te-be'],
    said: ['Zvijezda kosu raspustila,', 'češlja je na našem brdu,', 'ne pitaj je kud je pošla,', 'ne pita ni ona tebe.'],
    means: ['A star has let its hair come down', 'and combs it out upon our hill.', 'Don\'t ask it where it is going.', 'It isn\'t asking you.'],
  },
  white: {
    about: 'the white guest', made: 'The white guest is a fever. It was thought unwise to use the word.',
    sung: ['Bije-la go-šća | s_br-da do-šla', 'na vra-ta nam | ne ku-ca-la', 'sje-la po-sred | ku-će na-še', 'pa ne i-de | do pro-lje-ća'],
    said: ['Bijela gošća s brda došla,', 'na vrata nam ne kucala,', 'sjela posred kuće naše,', 'pa ne ide do proljeća.'],
    means: ['A white guest came down from the hill,', 'she did not knock on any door.', 'She sat down in the middle of the house', 'and will not leave before the spring.'],
  },
  bulb: {
    about: 'the glass pear', made: 'Made in the first week of electric light.',
    sung: ['Sta-kle-na nam | kru-ška vi-si', 'ne mi-ri-še | i ne zri-je', 'o-kre-ni joj | ma-lo u-vo', 'pa i o-na | ne-ka spa-va'],
    said: ['Staklena nam kruška visi,', 'ne miriše i ne zrije,', 'okreni joj malo uvo,', 'pa i ona neka spava.'],
    means: ['There is a glass pear hanging here', 'that has no smell and never ripens.', 'Give its little ear a twist', 'and let it go to sleep as well.'],
  },
  stranger: {
    about: 'the child from nowhere', made: 'Sung to a child nobody had brought.',
    sung: ['Ot-kud te-bi | o-ve o-či', 'ni-ko ov-dje | ne-ma ta-ke', 'spa-vaj sad ih | i-ma ne-ko', 'sad si na-še | tu-đe ma-lo'],
    said: ['Otkud tebi ove oči,', 'niko ovdje nema take,', 'spavaj, sad ih ima neko,', 'sad si naše tuđe malo.'],
    means: ['Where did you come by eyes like these?', 'Nobody here has ever had them.', 'Sleep now, somebody has them now.', 'You are our own small stranger.'],
  },
  quake: {
    about: 'the ground turning over', made: 'Made in the week when nobody slept indoors.',
    sung: ['O-kre-nu se | ze-mlja u snu', 'ka-o i ti | što se vr-tiš', 'po-pra-vi joj | jor-gan ma-lo', 'pa na-sta-vi | gdje si sta-o'],
    said: ['Okrenu se zemlja u snu,', 'kao i ti što se vrtiš,', 'popravi joj jorgan malo,', 'pa nastavi gdje si stao.'],
    means: ['The ground has turned over in its sleep,', 'the way you do, tossing about.', 'Straighten its quilt a little for it', 'and carry on from where you were.'],
  },
  mill: {
    about: 'the mill', made: 'For the years when somebody was always waiting at the mill with a child on one arm.',
    sung: ['Mlin se vr-ti | vo-da pje-va', 'bra-šno pa-da | ka-o vrije-me', 'sad je tvo-je | sad je mo-je', 'če-kaj re-da | do-ći će ti'],
    said: ['Mlin se vrti, voda pjeva,', 'brašno pada kao vrijeme,', 'sad je tvoje, sad je moje,', 'čekaj reda, doći će ti.'],
    means: ['The mill goes round, the water sings,', 'the flour is coming down like time.', 'Now it is yours, now it is mine.', 'Wait in the line and it will come.'],
  },
  grey: {
    about: 'the grey summer', made: 'Made in the year without a summer.',
    sung: ['Lje-to ni-je | do-la-zi-lo', 'po-sla-lo je | bra-ta svo-ga', 'si-vog ti-hog | bez po-klo-na', 'o-pro-sti mu | da-lek mu put'],
    said: ['Ljeto nije dolazilo,', 'poslalo je brata svoga,', 'sivog, tihog, bez poklona,', 'oprosti mu, dalek mu put.'],
    means: ['The summer did not come this year,', 'it sent its brother in its place,', 'grey and quiet, without presents.', 'Forgive him, he had far to come.'],
  },
  stone: {
    about: 'the stone that walks', made: 'Everybody knew what it was about, and it was sung in every house.',
    sung: ['Ka-men ho-da | dok ti spa-vaš', 'prst po prst pa | po-la pe-dlja', 'ne pi-taj ga | ko ga vo-di', 'i on će se | u-mo-ri-ti'],
    said: ['Kamen hoda dok ti spavaš,', 'prst po prst, pa pola pedlja,', 'ne pitaj ga ko ga vodi,', 'i on će se umoriti.'],
    means: ['The stone goes walking while you sleep,', 'a finger, a finger, half a span.', 'Don\'t ask who leads it by the hand.', 'One day it will be tired as well.'],
  },
  quiet: {
    about: 'the verse without words', made: 'It has no words and no tune. It is tapped on the child\'s back with the flat of the hand, and was made for a child who could not hear.',
    sung: [], said: ['·  ·  ·  ·     ·  ·  ·  ·', '·  ·  ·  ·     ·  ·  ·  ·'], means: ['(with the flat of the hand, on the back, until it works)'],
  },
};
