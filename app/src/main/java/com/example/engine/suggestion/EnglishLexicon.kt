package com.example.engine.suggestion

/**
 * Frequency-ranked English lexicon and high-confidence typo/contraction map
 * used by [SuggestionEngine] for accurate spelling correction and prefix completions.
 */
object EnglishLexicon {

    // Ordered roughly from highest everyday frequency to lower frequency so rank = index.
    val rankedWords: List<String> = (
        "the be to of and a in that have I it for not on with he as you do at " +
            "this but his by from they we say her she or an will my one all would there their what " +
            "so up out if about who get which go me when make can like time no just him know take " +
            "people into year your good some could them see other than then now look only come its over think also " +
            "back after use two how our work first well way even new want because any these give day most us " +
            "is are was were been being am has had did does doing done should must might may shall " +
            "very much more many most such here where why while before between through without around during however " +
            "still already always never often sometimes usually maybe probably definitely actually really truly " +
            "hello hi hey thanks thank please sorry excuse welcome goodbye bye morning afternoon evening night today " +
            "tomorrow yesterday week weekend month year hour minute second moment soon later early late " +
            "yes yeah sure okay fine great awesome amazing wonderful perfect lovely nice cool sweet brilliant " +
            "happy glad excited proud calm peaceful tired sleepy busy free ready almost done finished " +
            "love like enjoy appreciate miss care hope wish feel believe trust remember forget understand realize " +
            "know learn study teach read write type edit copy paste cut delete save send share post reply call text " +
            "message chat email letter note document file folder link photo image video audio music song movie " +
            "phone mobile laptop computer screen keyboard button menu settings profile account password privacy " +
            "home house room kitchen office school college university class teacher student work job career business " +
            "company team manager client project meeting schedule calendar plan task goal idea solution problem issue " +
            "question answer detail example reason result update change fix improve check test review confirm approve " +
            "friend friends family mother father mom dad brother sister wife husband son daughter child children baby " +
            "man woman person everyone someone anyone nobody everything something anything nothing somewhere anywhere " +
            "world country city town village street road place area space room building park garden beach mountain river " +
            "water coffee tea milk juice food breakfast lunch dinner snack meal fruit apple banana mango orange cake bread " +
            "weather sun rain wind cloud snow hot cold warm cool bright dark light shadow color red blue green yellow gold " +
            "black white silver purple pink brown gray orange " +
            "big small large little long short tall high low wide narrow deep fast quick slow easy simple hard difficult " +
            "strong weak heavy light full empty open close start begin end finish stop pause resume continue wait stay " +
            "leave arrive return travel trip flight train bus car bike walk run drive fly swim play watch listen sing dance " +
            "buy sell pay cost price money cash card bank order deliver ship track receipt invoice budget " +
            "health doctor hospital medicine exercise sleep rest energy strength heart mind body hand eye face voice smile " +
            "book page story poem news article blog report guide manual review comment feedback rating " +
            "beautiful handsome pretty cute elegant classic modern minimal artistic creative original unique special " +
            "important urgent necessary possible impossible available unavailable public private local global personal " +
            "different same similar opposite equal better best worse worst bigger biggest smaller smallest faster fastest " +
            "number count total average percent half quarter double triple single multiple several enough extra " +
            "zero one two three four five six seven eight nine ten twenty thirty forty fifty hundred thousand million " +
            "Monday Tuesday Wednesday Thursday Friday Saturday Sunday " +
            "January February March April May June July August September October November December " +
            "working going coming looking trying making taking getting giving finding telling asking saying talking " +
            "speaking listening watching reading writing typing pasting editing sending sharing helping showing " +
            "thinking feeling hoping wishing waiting staying leaving running walking playing eating drinking sleeping " +
            "learning studying teaching building creating designing testing fixing updating checking planning " +
            "worked called asked tried needed wanted seemed helped talked turned started showed heard played moved " +
            "lived believed happened provided included continued changed watched followed stopped created spoke allowed " +
            "added spent grew opened walked offered remembered loved considered appeared bought waited served sent " +
            "built stayed fell reached killed remained suggested raised passed sold required reported decided pulled " +
            "because although though unless until since while whereas whether either neither both each every another " +
            "myself yourself himself herself itself ourselves themselves " +
            "able unable afraid alive alone angry asleep awake aware busy careful certain clear clever comfortable " +
            "common complete confident correct crazy curious dangerous dead dear deep delicious direct dirty dry " +
            "empty exact excited expensive fair famous fantastic favorite final flat foreign formal fresh friendly " +
            "funny future general gentle giant glad global golden grand grateful guilty healthy helpful honest huge " +
            "human hungry ideal illegal immediate independent indoor initial inner innocent intelligent international " +
            "interesting jealous junior kind lazy legal likely local lonely loose loud lucky mad magic main major " +
            "married massive mature medical mental middle minor missing mixed mobile modern modest moral multiple " +
            "narrow national native natural nearby neat negative nervous normal northern obvious odd official " +
            "online ordinary organic original outdoor overall own pale parallel patient peaceful perfect permanent " +
            "personal physical plain plastic pleasant polite political poor popular positive potential powerful practical " +
            "precious present previous primary prime principal private probable professional proper proud psychological " +
            "public pure purple quick quiet rapid rare raw ready real realistic reasonable recent regular relative " +
            "relevant reliable religious remaining remote repair repeat replace reply report represent request require " +
            "research reserve resident resist resolve respect respond response responsible rest restaurant restore result " +
            "retain retire return reveal revenue reverse review revise revolution reward rhythm rice rich ride right " +
            "ring rise risk rival river road rock role roll roof room root rope rose rough round route routine row " +
            "royal rub rubber rude ruin rule ruler rumor run rural rush sad safe safety sail salad salary sale salt " +
            "same sample sand sandwich satellite satisfy sauce save scale scan scared scenario scene schedule scheme " +
            "scholar scholarship school science scientific scientist scope score scratch screen script sea search season " +
            "seat second secret secretary section sector secure security see seed seek seem segment seize select " +
            "selection self sell senate senator send senior sense sensitive sentence separate sequence series serious " +
            "servant serve service session set setting settle settlement seven several severe shade shadow shake shall " +
            "shallow shame shape share sharp she sheep sheet shelf shell shelter shift shine ship shirt shock shoe " +
            "shoot shop shore short shot should shoulder shout show shower shut shy sick side sigh sight sign signal " +
            "signature significance significant silence silent silk silly silver similar simple simply sin since sing " +
            "singer single sink sir sister sit site situation six size ski skill skin skirt sky slave sleep slice slide " +
            "slight slightly slip slope slow slowly small smart smell smile smoke smooth snap snow so soap soccer " +
            "social society sock soft software soil solar soldier solid solution solve some somebody somehow someone " +
            "something sometimes somewhat somewhere son song soon sophisticated sorry sort soul sound soup source south " +
            "southern space spare speak speaker special specialist species specific specifically speech speed spell " +
            "spelling spend spending spin spirit spiritual split spokesman sponsor sport spot spread spring square " +
            "squeeze stability stable staff stage stair stake stand standard standing star stare start state statement " +
            "station statistics status stay steady steal steam steel steep steer stem step stick stiff still stimulus " +
            "stir stock stomach stone stop storage store storm story straight strain strange stranger strategic strategy " +
            "stream street strength strengthen stress stretch strict strike string strip stroke strong strongly structure " +
            "struggle student studio study stuff stumble stupid style subject submit subsequent substance substantial " +
            "succeed success successful successfully such sudden suddenly sue suffer sufficient sugar suggest suggestion " +
            "suit suitable sum summary summer summit sun super superior supply support supporter suppose supposed supreme " +
            "sure surely surface surgery surprise surprised surprising surround survey survival survive survivor suspect " +
            "sustain swear sweep sweet swim swing switch symbol symptom system table tablespoon tactic tail take tale " +
            "talent talk tall tank tap tape target task taste tax taxpayer tea teach teacher teaching team tear teaspoon " +
            "technical technique technology teen teenager telephone telescope television tell temperature temporary ten " +
            "tend tendency tennis tension tent term terms terrible territory terror terrorism terrorist test testify " +
            "testimony testing text than thank thanks that the theater their them theme themselves then theory therapy " +
            "there therefore these they thick thin thing think thinking third thirty this those though thought thousand " +
            "threat threaten three throat through throughout throw thus ticket tie tight time tiny tip tire tired tissue " +
            "title to tobacco today toe together tomato tomorrow tone tongue tonight too tool tooth top topic toss total " +
            "totally touch tough tour tourist tournament toward towards tower town toy trace track trade tradition " +
            "traditional traffic tragedy trail train training transfer transform transformation transition translate " +
            "translation transportation trap trash travel treat treatment treaty tree tremendous trend trial tribe trick " +
            "trip troop trouble truck true truly trust truth try tube tunnel turn twelve twenty twice twin two type " +
            "typical typically ugly ultimate ultimately unable uncle under undergo understand understanding unfortunately " +
            "uniform union unique unit united universal universe university unknown unless unlike unlikely until unusual " +
            "up upon upper urban urge us use used useful user usual usually utility vacation valley valuable value " +
            "variable variation variety various vary vast vegetable vehicle venture version versus very vessel veteran " +
            "via victim victory video view viewer village violate violation violence violent virtually virtue virus " +
            "visible vision visit visitor visual vital voice volume volunteer vote voter vs vulnerable wage wait wake " +
            "walk wall wander want war warm warn warning wash waste watch water wave way we weak wealth wealthy weapon " +
            "wear weather wedding week weekend weekly weigh weight welcome welfare well west western wet whale what " +
            "whatever wheel when whenever where whereas wherever whether which while whisper white who whole whom whose " +
            "why wide widely widespread wife wild will willing win wind window wine wing winner winter wipe wire wisdom " +
            "wise wish with withdraw within without witness woman wonder wonderful wood wooden word work worker working " +
            "works workshop world worried worry worth would wound wrap write writer writing wrong yard yeah year yell " +
            "yellow yes yesterday yet yield you young your yours yourself youth zone " +
            "app apps android keyboard clipboard shortcut feature design theme artwork gallery museum vintage parchment"
        )
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .distinct()

    val wordRankMap: Map<String, Int> = rankedWords
        .mapIndexed { idx, w -> w.lowercase() to idx }
        .toMap()

    // Direct high-confidence typos, contractions, and phonetic misspellings
    val directCorrections: Map<String, String> = mapOf(
        "teh" to "the",
        "hte" to "the",
        "thw" to "the",
        "adn" to "and",
        "nad" to "and",
        "taht" to "that",
        "thta" to "that",
        "wiht" to "with",
        "wtih" to "with",
        "waht" to "what",
        "whta" to "what",
        "hwat" to "what",
        "form" to "form",
        "fron" to "from",
        "fomr" to "from",
        "yuo" to "you",
        "oyu" to "you",
        "jsut" to "just",
        "jstu" to "just",
        "knwo" to "know",
        "konw" to "know",
        "liek" to "like",
        "lkie" to "like",
        "tiem" to "time",
        "tme" to "time",
        "wrok" to "work",
        "owrk" to "work",
        "wrod" to "word",
        "gppd" to "good",
        "godo" to "good",
        "goood" to "good",
        "mornung" to "morning",
        "morining" to "morning",
        "moring" to "morning",
        "recieve" to "receive",
        "recive" to "receive",
        "beleive" to "believe",
        "belive" to "believe",
        "becuase" to "because",
        "becasue" to "because",
        "beacuse" to "because",
        "bcuz" to "because",
        "definately" to "definitely",
        "definitly" to "definitely",
        "definetly" to "definitely",
        "seperate" to "separate",
        "occured" to "occurred",
        "untill" to "until",
        "thier" to "their",
        "freind" to "friend",
        "frend" to "friend",
        "wierd" to "weird",
        "tommorow" to "tomorrow",
        "tomorow" to "tomorrow",
        "tommorrow" to "tomorrow",
        "tmrw" to "tomorrow",
        "realy" to "really",
        "relly" to "really",
        "alredy" to "already",
        "alreay" to "already",
        "probaly" to "probably",
        "probly" to "probably",
        "diffrent" to "different",
        "diferent" to "different",
        "intresting" to "interesting",
        "buisness" to "business",
        "busines" to "business",
        "goverment" to "government",
        "enviroment" to "environment",
        "langauge" to "language",
        "languge" to "language",
        "sentance" to "sentence",
        "wether" to "whether",
        "writting" to "writing",
        "comming" to "coming",
        "runing" to "running",
        "begining" to "beginning",
        "sucess" to "success",
        "necesary" to "necessary",
        "neccessary" to "necessary",
        "accomodate" to "accommodate",
        "beautful" to "beautiful",
        "beutiful" to "beautiful",
        "beautifull" to "beautiful",
        "bwsutiful" to "beautiful",
        "keybaord" to "keyboard",
        "keybord" to "keyboard",
        "mesage" to "message",
        "messege" to "message",
        "problrm" to "problem",
        "probelm" to "problem",
        "understamd" to "understand",
        "undertsand" to "understand",
        "importnat" to "important",
        "improtant" to "important",
        "speeling" to "spelling",
        "speling" to "spelling",
        "sugestion" to "suggestion",
        "sugestions" to "suggestions",
        "acurate" to "accurate",
        "acurately" to "accurately",
        "inteligent" to "intelligent",
        "behave" to "behave",
        "behaf" to "behave",
        "dont" to "don't",
        "cant" to "can't",
        "wont" to "won't",
        "didnt" to "didn't",
        "doesnt" to "doesn't",
        "isnt" to "isn't",
        "arent" to "aren't",
        "wasnt" to "wasn't",
        "werent" to "weren't",
        "havent" to "haven't",
        "hasnt" to "hasn't",
        "couldnt" to "couldn't",
        "shouldnt" to "shouldn't",
        "wouldnt" to "wouldn't",
        "im" to "I'm",
        "ive" to "I've",
        "ill" to "I'll",
        "id" to "I'd",
        "youre" to "you're",
        "youve" to "you've",
        "youll" to "you'll",
        "theyre" to "they're",
        "weve" to "we've",
        "thats" to "that's",
        "whats" to "what's",
        "heres" to "here's",
        "theres" to "there's",
        "lets" to "let's",
        "hes" to "he's",
        "shes" to "she's",
        "its" to "its",
        "helol" to "hello",
        "helo" to "hello",
        "hllo" to "hello",
        "thnaks" to "thanks",
        "thsnks" to "thanks",
        "tahnks" to "thanks",
        "thx" to "thanks",
        "plz" to "please",
        "pls" to "please",
        "plese" to "please",
        "sory" to "sorry",
        "srry" to "sorry",
        "happpy" to "happy",
        "hapy" to "happy",
        "awesom" to "awesome",
        "awsome" to "awesome",
        "wonderfull" to "wonderful",
        "pefect" to "perfect",
        "prefect" to "perfect"
    )
}
