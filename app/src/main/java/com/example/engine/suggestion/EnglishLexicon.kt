package com.example.engine.suggestion

/**
 * Frequency-ranked English lexicon (~2,400+ everyday, academic, technical, and inflected words)
 * plus a high-confidence typo/phonetic/contraction correction map used by [SuggestionEngine].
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
            "very much more many such here where why while before between through without around during however " +
            "still already always never often sometimes usually maybe probably definitely actually really truly " +
            "hello hi hey thanks thank please sorry excuse welcome goodbye bye morning afternoon evening night today " +
            "tomorrow yesterday week weekend month hour minute second moment soon later early late " +
            "yes yeah sure okay ok fine great awesome amazing wonderful perfect lovely nice cool sweet brilliant " +
            "happy glad excited proud calm peaceful tired sleepy busy free ready almost finished " +
            "love enjoy appreciate miss care hope wish feel believe trust remember forget understand realize " +
            "learn study teach read write type edit copy paste cut delete save send share post reply call text " +
            "message chat email letter note document file folder link photo image video audio music song movie " +
            "phone mobile laptop computer screen keyboard button menu settings profile account password privacy " +
            "home house room kitchen office school college university class teacher student job career business " +
            "company team manager client project meeting schedule calendar plan task goal idea solution problem issue " +
            "question answer detail example reason result update change fix improve check test review confirm approve " +
            "friend friends family mother father mom dad brother sister wife husband son daughter child children baby " +
            "man woman person everyone someone anyone nobody everything something anything nothing somewhere anywhere " +
            "world country city town village street road place area space building park garden beach mountain river " +
            "water coffee tea milk juice food breakfast lunch dinner snack meal fruit apple banana mango orange cake bread " +
            "weather sun rain wind cloud snow hot cold warm bright dark light shadow color red blue green yellow gold " +
            "black white silver purple pink brown gray " +
            "big small large little long short tall high low wide narrow deep fast quick slow easy simple hard difficult " +
            "strong weak heavy full empty open close start begin end finish stop pause resume continue wait stay " +
            "leave arrive return travel trip flight train bus car bike walk run drive fly swim play watch listen sing dance " +
            "buy sell pay cost price money cash card bank order deliver ship track receipt invoice budget " +
            "health doctor hospital medicine exercise sleep rest energy strength heart mind body hand eye face voice smile " +
            "book page story poem news article blog report guide manual comment feedback rating " +
            "beautiful handsome pretty cute elegant classic modern minimal artistic creative original unique special " +
            "important urgent necessary possible impossible available unavailable public private local global personal " +
            "different same similar opposite equal better best worse worst bigger biggest smaller smallest faster fastest " +
            "number count total average percent half quarter double triple single multiple several enough extra " +
            "zero three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen " +
            "eighteen nineteen twenty thirty forty fifty sixty seventy eighty ninety hundred thousand million billion " +
            "Monday Tuesday Wednesday Thursday Friday Saturday Sunday " +
            "January February March April May June July August September October November December " +
            "working going coming looking trying making taking getting giving finding telling asking saying talking " +
            "speaking listening watching reading writing typing pasting editing sending sharing helping showing " +
            "thinking feeling hoping wishing waiting staying leaving running walking playing eating drinking sleeping " +
            "learning studying teaching building creating designing testing fixing updating checking planning " +
            "downloading installing uploading syncing searching browsing scrolling tapping clicking pressing " +
            "worked called asked tried needed wanted seemed helped talked turned started showed heard played moved " +
            "lived believed happened provided included continued changed watched followed stopped created spoke allowed " +
            "added spent grew opened walked offered remembered loved considered appeared bought waited served sent " +
            "built stayed fell reached killed remained suggested raised passed sold required reported decided pulled " +
            "downloaded installed updated verified confirmed completed cancelled canceled failed succeeded " +
            "although though unless until since whereas whether either neither both each every another " +
            "myself yourself himself herself itself ourselves themselves " +
            "able unable afraid alive alone angry asleep awake aware careful certain clear clever comfortable " +
            "common complete confident correct crazy curious dangerous dead dear delicious direct dirty dry " +
            "exact expensive fair famous fantastic favorite final flat foreign formal fresh friendly " +
            "funny future general gentle giant golden grand grateful guilty healthy helpful honest huge " +
            "human hungry ideal illegal immediate independent indoor initial inner innocent intelligent international " +
            "interesting jealous junior kind lazy legal likely lonely loose loud lucky mad magic main major " +
            "married massive mature medical mental middle minor missing mixed modest moral " +
            "national native natural nearby neat negative nervous normal northern obvious odd official " +
            "online offline ordinary organic outdoor overall own pale parallel patient permanent " +
            "physical plain plastic pleasant polite political poor popular positive potential powerful practical " +
            "precious present previous primary prime principal probable professional proper psychological " +
            "pure quiet rapid rare raw real realistic reasonable recent regular relative " +
            "relevant reliable religious remaining remote repair repeat replace represent request require " +
            "research reserve resident resist resolve respect respond response responsible restaurant restore " +
            "retain retire reveal revenue reverse revise revolution reward rhythm rice rich ride right " +
            "ring rise risk rival rock role roll roof root rope rose rough round route routine row " +
            "royal rub rubber rude ruin rule ruler rumor rural rush sad safe safety sail salad salary sale salt " +
            "sample sand sandwich satellite satisfy sauce scale scan scared scenario scene scheme " +
            "scholar scholarship science scientific scientist scope score scratch script sea search season " +
            "seat secret secretary section sector secure security seed seek seem segment seize select " +
            "selection self senate senator senior sense sensitive sentence separate sequence series serious " +
            "servant serve service session set setting settle settlement severe shade shake " +
            "shallow shame shape sharp sheep sheet shelf shell shelter shift shine ship shirt shock shoe " +
            "shoot shop shore shot shoulder shout shower shut shy sick side sigh sight sign signal " +
            "signature significance significant silence silent silk silly simply sin sing " +
            "singer sink sir sit site situation size ski skill skin skirt sky slave slice slide " +
            "slight slightly slip slope slowly smart smell smoke smooth snap soap soccer " +
            "social society sock soft software soil solar soldier solid solve somebody somehow " +
            "somewhat sophisticated sort soul sound soup source south " +
            "southern spare speak speaker specialist species specific specifically speech speed spell " +
            "spelling spend spending spin spirit spiritual split spokesman sponsor sport spot spread spring square " +
            "squeeze stability stable staff stage stair stake stand standard standing star stare state statement " +
            "station statistics status steady steal steam steel steep steer stem step stick stiff stimulus " +
            "stir stock stomach stone storage store storm straight strain strange stranger strategic strategy " +
            "stream strengthen stress stretch strict strike string strip stroke strongly structure " +
            "struggle studio stuff stumble stupid style subject submit subsequent substance substantial " +
            "succeed success successful successfully sudden suddenly sue suffer sufficient sugar suggest suggestion " +
            "suit suitable sum summary summer summit super superior supply support supporter suppose supposed supreme " +
            "surely surface surgery surprise surprised surprising surround survey survival survive survivor suspect " +
            "sustain swear sweep swing switch symbol symptom system table tablespoon tactic tail tale " +
            "talent tank tap tape target taste tax taxpayer teaching tear teaspoon " +
            "technical technique technology teen teenager telephone telescope television tell temperature temporary " +
            "tend tendency tennis tension tent term terms terrible territory terror terrorism terrorist testify " +
            "testimony theater theme theory therapy therefore thick thin thing third those thought " +
            "threat threaten throat throughout throw thus ticket tie tight tiny tip tire tissue " +
            "title tobacco toe together tomato tone tongue tonight too tool tooth top topic toss " +
            "totally touch tough tour tourist tournament toward towards tower toy trace trade tradition " +
            "traditional traffic tragedy trail training transfer transform transformation transition translate " +
            "translation transportation trap trash treat treatment treaty tree tremendous trend trial tribe trick " +
            "troop trouble truck truth try tube tunnel turn twice twin typical typically ugly ultimate ultimately " +
            "uncle under undergo understanding unfortunately uniform union unit united universal universe unknown " +
            "unlike unlikely unusual upon upper urban urge used useful user utility vacation valley valuable value " +
            "variable variation variety various vary vast vegetable vehicle venture version versus vessel veteran " +
            "via victim victory view viewer violate violation violence violent virtually virtue virus " +
            "visible vision visit visitor visual vital volume volunteer vote voter vulnerable wage wake " +
            "wall wander war warn warning wash waste wave wealth wealthy weapon " +
            "wear wedding weekly weigh weight welfare west western wet whale whatever wheel whenever " +
            "wherever whisper whole whom whose widely widespread wild willing win window wine wing winner winter " +
            "wipe wire wisdom wise withdraw within witness wonder wood wooden word worker works workshop worried " +
            "worry worth wound wrap writer wrong yard yell yet yield young yours youth zone " +
            // High-value commonly misspelled, academic, phonetic, and tech words
            "accommodate accommodation accompany accomplish accomplishment accurate accurately achieve achievement " +
            "acknowledge acknowledgment acquire acquisition address adequate adjacent adjust administration " +
            "advantageous advertisement advice advise aesthetic affiliate afford agency agenda aggressive " +
            "agreement algorithm allocate allowance amateur ambiguous amendment analysis analyze ancestor " +
            "ancient anniversary announce announcement annual anonymous anticipate anxiety anxious apologize " +
            "apology apparent apparently appeal appearance appetite applause appliance applicable application " +
            "appointment appreciate appreciation approach appropriate approval approximate architecture archive " +
            "argument arithmetic arrangement arrogant artificial ascend ascertain aspect aspiration assemble " +
            "assembly assert assess assessment asset assign assignment assist assistance assistant associate " +
            "association assume assumption assurance assure astonish athlete athletic atmosphere attach " +
            "attachment attain attempt attend attendance attention attitude attorney attract attraction attractive " +
            "attribute audience audit authentic authenticate authentication author authority authorize automatic " +
            "automatically automobile autonomous autumn auxiliary availability avenue awkward bachelor backup " +
            "balance balcony balloon banana bandwidth bargain barrier baseline battery behavior behaviour " +
            "beneficial benefit beverage bicycle biology birthday biscuit bizarre blanket blessing bluetooth " +
            "bookmark boundary bouquet bracelet bracket brainstorm breathe breathing breeze briefcase broadcast " +
            "brochure browser bruise bubble bucket budget buffet bulletin bundle bureaucracy burial cabinet " +
            "cafeteria calculate calculation calculator calibrate campaign campus cancel cancellation candidate " +
            "canvas capability capable capacity capsule captain caption capture carbohydrate carbon career " +
            "carefully carpenter carriage carrier cartoon cascade cassette castle casual casualty catalog " +
            "catalogue catastrophe category cathedral caution cautious ceiling celebrate celebration celebrity " +
            "cellular cemetery census century ceramic ceremony certainty certificate certification certify " +
            "chairman challenge chamber champion championship chaos chapter character characteristic characterize " +
            "charity charm charter chase cheerful cheese chef chemical chemistry cheque cherish chest " +
            "chocolate choice choir cholesterol choose chorus chronic chronological chunk church cigarette " +
            "cinema cinnamon circle circuit circular circulate circulation circumstance circus citizen citizenship " +
            "civilian civilization clarify clarity classic classical classification classify classroom clause " +
            "cleanliness clearance clerk cleverness click cliff climate climax clinic clinical clipboard " +
            "clockwise closet closure clumsy cluster coach coal coalition coarse coast coastal coating " +
            "cocktail coconut code coding coefficient coffee coherence coherent coincide coincidence collaborate " +
            "collaboration collapse collar colleague collect collection collective collector collision colonel " +
            "colonial colony colorful column combat combination combine comedy comfort comic command commander " +
            "commence commend comment commentary commerce commercial commission commit commitment committee " +
            "commodity communicate communication community commute compact companion companionship comparable " +
            "comparative compare comparison compartment compass compassion compatible compel compensate " +
            "compensation compete competence competent competition competitive competitor compile complain " +
            "complaint complement complementary completion complex complexity compliance complicate complicated " +
            "complication compliment comply component compose composer composite composition compound comprehend " +
            "comprehension comprehensive compress compression comprise compromise compulsory compute conceive " +
            "concentrate concentration concept conception concern concerned concert concession concise conclude " +
            "conclusion concrete condemn condense condition conduct conductor conference confess confession " +
            "confidence confidential configuration configure confine confirm confirmation conflict conform " +
            "confront confuse confusion congratulate congratulations congress conjunction connect connection " +
            "conquer conscience conscious consciousness consecutive consensus consent consequence consequently " +
            "conservation conservative consider considerable consideration consist consistency consistent console " +
            "consolidate constant constantly constitute constitution constraint construct construction consult " +
            "consultant consultation consume consumer consumption contact contain container contaminate " +
            "contemplate contemporary contempt contend content contest context continent continual continually " +
            "continuation continuity continuous contract contradiction contrary contrast contribute contribution " +
            "control controversial controversy convenience convenient convention conventional conversation convert " +
            "convey convict conviction convince cook cookie cooperate cooperation cooperative coordinate " +
            "coordination coordinator copper copyright cordial core corporate corporation correct correction " +
            "correctly correlate correlation correspond correspondence correspondent corridor corrupt corruption " +
            "cosmetic cosmic costume cottage cotton couch cough council counsel counselor counter counterpart " +
            "countless countryside county couple coupon courage courageous course court courtesy cousin cover " +
            "coverage coward cozy crack craft crash crawl craze cream create creation creativity creator " +
            "creature credential credibility credible credit crew cricket crime criminal cripple crisis crisp " +
            "criteria criterion critic critical criticism criticize crop cross crossing crowd crown crucial " +
            "crude cruel cruise crumb crush crust crystal cube cucumber cue cuisine cultivate cultivation " +
            "cultural culture cumulative cupboard curb cure curiosity curious curl currency current currently " +
            "curriculum curry curtain curve cushion custom customer customize cute cycle cylinder daily dairy " +
            "damage damp danger dare daring dark darkness darling dart dashboard data database date dawn " +
            "daylight dazzle deadline deadly deaf deal dealer dealing dean debate debris debt decade decay " +
            "deceit deceive decent deception decide decision decisive deck declaration declare decline decorate " +
            "decoration decorative decrease dedicate dedication deduct deed deem default defeat defect defend " +
            "defendant defense defensive defer deficiency deficit define definite definition definitive degrade " +
            "degree delay delegate delegation deliberate delicate delight delightful deliver delivery demand " +
            "democracy democratic demonstrate demonstration denial dense density dental dentist deny depart " +
            "department departure depend dependable dependence dependent depict deploy deployment deposit " +
            "depress depression deprive depth deputy derive descend descent describe description desert deserve " +
            "design designate designer desirable desire desk desktop despair desperate despite dessert destination " +
            "destiny destroy destruction destructive detach detail detect detection detective detector determine " +
            "determination develop developer development device devil devise devote devotion diabetes diagnose " +
            "diagnosis diagonal diagram dial dialect dialogue diameter diamond diary dictate dictionary diet " +
            "differ difference difficulty digest digestion digital dignity dilemma diligent dilute dimension " +
            "diminish dine dining diploma diplomat diplomatic direction directly director directory disability " +
            "disable disadvantage disagree disagreement disappear disappoint disappointment disaster disc discard " +
            "discipline disclose disclosure discount discourage discover discovery discreet discrepancy discrete " +
            "discretion discriminate discrimination discuss discussion disease disguise disgust dish dishonest " +
            "disk dislike dismiss disorder dispatch dispense disperse displace display disposal dispose dispute " +
            "disrupt disruption dissolve distance distant distinct distinction distinctive distinguish distort " +
            "distract distress distribute distribution district disturb disturbance dive diverse diversity divide " +
            "dividend divine division divorce dizzy dock doctrine documentary dodge doll dollar domain domestic " +
            "dominant dominate donate donation donkey donor doom door doorway dose dot doubt doubtful dough " +
            "downtown dozen draft drag dragon drain drama dramatic dramatically drape drastic draw drawer " +
            "drawing dread dream dreary dress drift drill drink drip drive driver drop drought drown drug drum " +
            "drunk dual dub duck due duel dull dumb dump dune duplicate durable duration dusk dust dusty duty " +
            "dwarf dwell dynamic eager eagle ear earlier earn earnest earnings earth earthquake ease easily east " +
            "eastern easy eat echo eclipse ecology economic economics economy ecosystem edge edible edition " +
            "editor editorial educate education educational educator effect effective effectively efficiency " +
            "efficient effort egg ego eight elaborate elastic elbow elder elderly elect election electric " +
            "electrical electricity electronic electronics elegance elegant element elementary elephant elevate " +
            "elevation elevator eleven eligible eliminate elite eloquent else elsewhere email embark embarrass " +
            "embarrassment embassy embed embody embrace emerge emergence emergency emission emit emotion " +
            "emotional emperor emphasis emphasize empire employ employee employer employment empower enable " +
            "enact enclose encounter encourage encouragement encyclopedia endeavor endless endorse endorsement " +
            "endure enemy energetic enforce enforcement engage engagement engine engineer engineering enhance " +
            "enhancement enjoyable enjoyment enormous enquire enquiry enrich enroll enrollment ensure enter " +
            "enterprise entertain entertainment enthusiasm enthusiastic entire entirely entitle entity entrance " +
            "entrepreneur entry envelope environment environmental envy episode equal equality equally equation " +
            "equator equip equipment equivalent era erase erect erode erosion error escape escort especially " +
            "essay essence essential essentially establish establishment estate estimate eternal ethic ethical " +
            "ethics ethnic evacuate evaluate evaluation evaporate eve even evening event eventual eventually " +
            "ever every everyday everyone everything everywhere evidence evident evil evoke evolution evolve " +
            "exactly exaggerate exaggeration exam examination examine example exceed excel excellence excellent " +
            "except exception exceptional excess excessive exchange excite excitement exciting exclaim exclude " +
            "exclusion exclusive excursion execute execution executive exempt exercise exert exhaust exhibit " +
            "exhibition exile exist existence exit exotic expand expansion expect expectation expedition expel " +
            "expenditure expense experience experiment experimental expert expertise expire explain explanation " +
            "explicit explode exploit exploration explore explosion explosive export expose exposure express " +
            "expression exquisite extend extension extensive extent exterior external extinct extinction extra " +
            "extract extraordinary extravagant extreme extremely eye eyebrow fabric face facilitate facility " +
            "fact factor factory faculty fade fail failure faint fair fairly fairy faith faithful fake fall " +
            "false fame familiar familiarity family famine famous fan fancy fantastic fantasy far fare farewell " +
            "farm farmer farming fascinate fashion fashionable fast fasten fat fatal fate father fatigue fault " +
            "favor favorable favorite fax fear feasible feast feat feather feature federal federation fee feed " +
            "feedback feel feeling fellow fellowship female feminine fence ferry fertile fertilizer festival " +
            "fetch fever few fiber fiction field fierce fifteen fifth fifty fig fight figure file fill film " +
            "filter final finally finance financial find finding fine finger finish finite fire firearm " +
            "fireplace firework firm firmly first fiscal fish fisherman fist fit fitness five fix fixture flag " +
            "flame flank flash flask flat flavor flaw flee fleet flesh flexible flight fling flip float flock " +
            "flood floor flour flourish flow flower flu fluctuate fluent fluid flush flute flutter fly foam " +
            "focal focus fog fold folder folk follow follower following fond font food fool foolish foot " +
            "football footage footprint footstep forbid force forecast forehead foreign foreigner foresee forest " +
            "forever forge forget forgive fork form formal format formation former formula formulate fort forth " +
            "fortnight fortunate fortunately fortune forty forum forward fossil foster foul found foundation " +
            "founder fountain four fourth fox fraction fracture fragile fragment fragrance frame framework frank " +
            "fraud free freedom freely freeze freight frequent frequently fresh friction friday fridge friend " +
            "friendly friendship fright frighten fringe frog from front frontier frost frown frozen fruit " +
            "frustrate frustration fry fuel fulfill full fully fun function functional fund fundamental funeral " +
            "funny fur furious furnace furnish furniture further furthermore fury fuse fusion fuss future " +
            "gadget gain galaxy gallery gallon gamble game gang gap garage garbage garden garlic garment gas " +
            "gasp gate gather gauge gaze gear gem gender gene general generally generate generation generator " +
            "generous genetic genius genre gentle gentleman genuine geography geometry germ gesture get ghost " +
            "giant gift giggle ginger giraffe girl give glad glamour glance glare glass gleam glide glimpse " +
            "glitter global globe gloom gloomy glorious glory gloss glove glow glue gnome go goal goat god " +
            "gold golden golf good goodbye goods goose gorgeous gospel gossip govern government governor grab " +
            "grace graceful grade gradual gradually graduate graduation grain gram grammar grand grandfather " +
            "grandmother grant grape graph graphic grasp grass grateful gratitude grave gravel gravity gray " +
            "graze grease great greatly greed greedy green greet greeting grey grid grief grieve grill grim " +
            "grin grind grip groan grocery groom groove gross ground group grove grow growth guarantee guard " +
            "guardian guess guest guidance guide guideline guilt guilty guitar gulf gum gun guru gut guy gym " +
            "habit habitat hack hail hair half hall halt ham hammer hamper hand handbag handful handicap " +
            "handkerchief handle handsome handwriting handy hang happen happiness happy harass harbor hard " +
            "harden hardly hardship hardware hardy harm harmful harmless harmony harness harp harsh harvest " +
            "haste hasty hat hatch hate hatred haul haunt have haven hawk hay hazard head headache headline " +
            "headquarters heal health healthy heap hear hearing heart heat heater heaven heavily heavy hedge " +
            "heel height heir helicopter hell hello helmet help helpful helpless hemisphere hen hence herb herd " +
            "here heritage hero heroic heroine hesitate hesitation hey hidden hide hierarchy high highlight " +
            "highly highway hike hill him himself hint hip hire his historian historic historical history hit " +
            "hitch hive hobby hockey hold holder hole holiday hollow holy home homeland homeless homemade " +
            "homework honest honesty honey honor honorable hood hook hop hope hopeful hopeless horizon horizontal " +
            "horn horrible horror horse hose hospital host hostage hostel hostile hot hotel hour house household " +
            "housing hover how however howl hub hug huge hull human humanitarian humanity humble humid humidity " +
            "humiliate humor humorous hundred hunger hungry hunt hunter hurdle hurl hurricane hurry hurt husband " +
            "hush hut hybrid hydrogen hygiene hymn hypothesis " +
            "knife knight knit knob knock knot know knowledge " +
            "pharmacy phenomenon philosophy photo photograph photography phrase physical physics piano " +
            "pneumonia psychology psychiatrist psychological rhythm wrist write writer writing wrong wrote " +
            "app apps android apk github release repository version changelog installer update updates updater " +
            "permission permissions signature certificate fingerprint workflow keyboard clipboard shortcut " +
            "suggestion suggestions autocorrect spellcheck emoji emojis theme themes amoled parchment gallery"
        )
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .distinct()

    val wordRankMap: Map<String, Int> = rankedWords
        .mapIndexed { idx, w -> w.lowercase() to idx }
        .toMap()

    // Direct high-confidence typos, phonetic misspellings, and contractions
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
        "reciept" to "receipt",
        "beleive" to "believe",
        "belive" to "believe",
        "becuase" to "because",
        "becasue" to "because",
        "beacuse" to "because",
        "bcuz" to "because",
        "ecause" to "because",
        "definately" to "definitely",
        "definitly" to "definitely",
        "definetly" to "definitely",
        "seperate" to "separate",
        "occured" to "occurred",
        "occassion" to "occasion",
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
        "succesful" to "successful",
        "necesary" to "necessary",
        "neccessary" to "necessary",
        "accomodate" to "accommodate",
        "recomend" to "recommend",
        "reccomend" to "recommend",
        "embarass" to "embarrass",
        "calender" to "calendar",
        "maintenence" to "maintenance",
        "priviledge" to "privilege",
        "gaurantee" to "guarantee",
        "foriegn" to "foreign",
        "greatful" to "grateful",
        "independant" to "independent",
        "knowlege" to "knowledge",
        "libary" to "library",
        "lisence" to "license",
        "persistant" to "persistent",
        "posession" to "possession",
        "publically" to "publicly",
        "refered" to "referred",
        "relavant" to "relevant",
        "repitition" to "repetition",
        "restaraunt" to "restaurant",
        "rythm" to "rhythm",
        "secratary" to "secretary",
        "similiar" to "similar",
        "sincerly" to "sincerely",
        "speach" to "speech",
        "suprise" to "surprise",
        "temperture" to "temperature",
        "truely" to "truly",
        "unfortunatly" to "unfortunately",
        "vaccum" to "vacuum",
        "visable" to "visible",
        "wedensday" to "Wednesday",
        "febuary" to "February",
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
        "behaf" to "behave",
        "fone" to "phone",
        "foto" to "photo",
        "nife" to "knife",
        "gost" to "ghost",
        "sychology" to "psychology",
        "rite" to "write",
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
        "prefect" to "perfect",
        "instal" to "install",
        "instaler" to "installer",
        "donwload" to "download",
        "downlaod" to "download",
        "udapte" to "update",
        "upadte" to "update"
    )
}
