package com.example.ime

enum class EmojiCategory(val label: String, val shortLabel: String, val icon: String) {
    RECENT("Frequent", "Recent", "🕒"),
    SMILEYS("Smileys & Emotion", "Smileys", "😀"),
    PEOPLE("People & Gestures", "People", "👋"),
    HEARTS("Hearts & Love", "Love", "❤️"),
    ANIMALS("Animals & Nature", "Nature", "🦋"),
    FOOD("Food & Drink", "Food", "🍕"),
    TRAVEL("Travel & Places", "Travel", "✈️"),
    ACTIVITIES("Activities & Fun", "Fun", "⚽"),
    OBJECTS("Objects & Tech", "Objects", "💡"),
    SYMBOLS("Symbols & Flags", "Flags", "✨")
}

enum class EmojiSkinTone(val label: String, val swatch: String, val modifier: String) {
    DEFAULT("Default", "🟡", ""),
    LIGHT("Light", "🏻", "\uD83C\uDFFB"),
    MEDIUM_LIGHT("Medium-Light", "🏼", "\uD83C\uDFFC"),
    MEDIUM("Medium", "🏽", "\uD83C\uDFFD"),
    MEDIUM_DARK("Medium-Dark", "🏾", "\uD83C\uDFFE"),
    DARK("Dark", "🏿", "\uD83C\uDFFF")
}

/**
 * Comprehensive offline emoji catalog featuring 1,100+ curated Unicode emojis across
 * 10 diverse categories with dynamic skin-tone variation support for hands and people.
 */
object EmojiCatalog {

    private val skinToneCapable: Set<String> = setOf(
        "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "🫳", "🫴", "👌", "🤌", "🤏", "✌️", "🤞",
        "🫰", "🤟", "🤘", "🤙", "👈", "👉", "👆", "🖕", "👇", "☝️", "🫵", "👍", "👎", "✊",
        "👊", "🤛", "🤜", "👏", "🙌", "🫶", "👐", "🤲", "🙏", "✍️", "💅", "🤳", "💪", "🦵",
        "🦶", "👂", "🦻", "👃", "👶", "👧", "🧒", "👦", "👩", "🧑", "👨", "👵", "🧓", "👴",
        "👮", "🕵️", "💂", "🥷", "👷", "🫅", "🤴", "👸", "👳", "👲", "🧕", "🤵", "👰", "🤰",
        "🫃", "🫄", "🤱", "👼", "🎅", "🤶", "🦸", "🦹", "🧙", "🧚", "🧛", "🧜", "🧝", "💆",
        "💇", "🚶", "🧍", "🧎", "🏃", "💃", "🕺", "🕴️", "🧖", "🧗", "🏇", "🏂", "🏌️", "🏄",
        "🚣", "🏊", "⛹️", "🏋️", "🚴", "🚵", "🤸", "🤽", "🤾", "🤹", "🧘", "🛀", "🛌", "🙋",
        "🧏", "🙇", "🤦", "🤷", "💁", "🙅", "🙆", "🙎", "🙍"
    )

    fun supportsSkinTone(emoji: String): Boolean = emoji in skinToneCapable

    fun applySkinTone(emoji: String, tone: EmojiSkinTone): String {
        if (tone == EmojiSkinTone.DEFAULT || !supportsSkinTone(emoji)) return emoji
        val cleaned = emoji.replace("\uFE0F", "")
        return cleaned + tone.modifier
    }

    fun skinToneVariants(emoji: String): List<String> {
        if (!supportsSkinTone(emoji)) return listOf(emoji)
        return EmojiSkinTone.entries.map { applySkinTone(emoji, it) }
    }

    private fun parseGrid(raw: String): List<String> =
        raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.distinct()

    val byCategory: Map<EmojiCategory, List<String>> = mapOf(
        EmojiCategory.SMILEYS to parseGrid(
            """
            😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 🫠 😉 😊 😇 🥰 😍 🤩 😘 😗 ☺️ 😚 😙 🥲
            😋 😛 😜 🤪 😝 🤑 🤗 🤭 🫢 🫣 🤫 🤔 🫡 🤐 🤨 😐 😑 😶 🫥 😶‍🌫️ 😏 😒 🙄 😬
            😮‍💨 🤥 🫨 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🤧 🥵 🥶 🥴 😵 😵‍💫 🤯 🤠 🥳 🥸 😎
            🤓 🧐 😕 🫤 😟 🙁 ☹️ 😮 😯 😲 😳 🥺 🥹 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞
            😓 😩 😫 🥱 😤 😡 😠 🤬 😈 👿 💀 ☠️ 💩 🤡 👹 👺 👻 👽 👾 🤖 😺 😸 😹 😻
            😼 😽 🙀 😿 😾 🙈 🙉 🙊 💋 💯 💢 💥 💫 💦 💨 🕳️ 💬 👁️‍🗨️ 🗨️ 🗯️ 💭 💤
            👋🏻 ❤️‍🔥 🥹 🫠 🫣 🫡 🫰 🫶 😮‍💨 😶‍🌫️ 😵‍💫 🙂‍horizontal 🙂‍↔️ 🙂‍↕️
            """.replace("🙂‍horizontal", "")
        ),

        EmojiCategory.PEOPLE to parseGrid(
            """
            👋 🤚 🖐️ ✋ 🖖 🫱 🫲 🫳 🫴 🫷 🫸 👌 🤌 🤏 ✌️ 🤞 🫰 🤟 🤘 🤙 👈 👉 👆 🖕
            👇 ☝️ 🫵 👍 👎 ✊ 👊 🤛 🤜 👏 🙌 🫶 👐 🤲 🤝 🙏 ✍️ 💅 🤳 💪 🦾 🦿 🦵 🦶
            👂 🦻 👃 🧠 🫀 🫁 🦷 🦴 👀 👁️ 👅 👄 🫦 👶 🧒 👦 👧 🧑 👱 👨 🧔 👩 🧓 👴
            👵 🙍 🙎 🙅 🙆 💁 🙋 🧏 🙇 🤦 🤷 👮 🕵️ 💂 🥷 👷 🫅 🤴 👸 👳 👲 🧕 🤵 👰
            🤰 🫃 🫄 🤱 👼 🎅 🤶 🦸 🦹 🧙 🧚 🧛 🧜 🧝 🧞 🧟 🧌 💆 💇 🚶 🧍 🧎 🏃 💃
            🕺 🕴️ 👯 🧖 🧗 🤺 🏇 ⛷️ 🏂 🏌️ 🏄 🚣 🏊 ⛹️ 🏋️ 🚴 🚵 🤸 🤼 🤽 🤾 🤹 🧘 🛀
            🛌 👩‍💻 👨‍💻 👩‍🎨 👨‍🎨 👩‍🔬 👨‍🔬 👩‍⚕️ 👨‍⚕️ 👩‍🎓 👨‍🎓 👩‍🏫 👨‍🏫 👩‍🍳 👨‍🍳 👩‍🚀 👨‍🚀
            👩‍🎤 👨‍🎤 👩‍✈️ 👨‍✈️ 👩‍🚒 👨‍🚒 👩‍⚖️ 👨‍⚖️ 👩‍🌾 👨‍🌾 👩‍🔧 👨‍🔧 👩‍💼 👨‍💼 👫 👬 👭
            👨‍👩‍👧 👨‍👩‍👦 👨‍👩‍👧‍👦 🗣️ 👤 👥 🫂 👣
            """
        ),

        EmojiCategory.HEARTS to parseGrid(
            """
            ❤️ 🩷 🧡 💛 💚 💙 🩵 💜 🤎 🖤 🩶 🤍 💔 ❤️‍🔥 ❤️‍🩹 ❣️ 💕 💞 💓 💗 💖 💘 💝
            💟 💌 💋 💍 💎 💐 🌹 🥀 🌺 🌸 🌼 🌷 🪷 ✨ 💫 🌟 ⭐ 🌠 🎆 🎇 🥂 🍾 🎀 🎁
            🧸 🫶 💑 👩‍❤️‍👨 👨‍❤️‍👨 👩‍❤️‍👩 💏 👩‍❤️‍💋‍👨 👨‍❤️‍💋‍👨 👩‍❤️‍💋‍👩 😍 🥰 😘 😚 😙 🥺 🥹 🤗 🫂
            🕊️ 🦢 🦋 🌙 🌈 ☁️ 🎶 🎵 💒 🕯️ 🪞 💌
            """
        ),

        EmojiCategory.ANIMALS to parseGrid(
            """
            🐵 🐒 🦍 🦧 🐶 🐕 🦮 🐕‍🦺 🐩 🐺 🦊 🦝 🐱 🐈 🐈‍⬛ 🦁 🐯 🐅 🐆 🐴 🫎 🫏 🐎 🦄
            🦓 🦌 🦬 🐮 🐂 🐃 🐄 🐷 🐖 🐗 🐽 🐏 🐑 🐐 🐪 🐫 🦙 🦒 🐘 🦣 🦏 🦛 🐭 🐁
            🐀 🐹 🐰 🐇 🐿️ 🦫 🦔 🦇 🐻 🐻‍❄️ 🐨 🐼 🦥 🦦 🦨 🦘 🦡 🐾 🦃 🐔 🐓 🐣 🐤 🐥
            🐦 🐧 🕊️ 🦅 🦆 🦢 🦉 🦤 🪶 🦩 🦚 🦜 🪽 🐦‍⬛ 🪿 🐸 🐊 🐢 🦎 🐍 🐲 🐉 🦕 🦖
            🐳 🐋 🐬 🦭 🐟 🐠 🐡 🦈 🐙 🐚 🪸 🪼 🐌 🦋 🐛 🐜 🐝 🪲 🐞 🦗 🪳 🕷️ 🕸️ 🦂
            🦟 🪰 🪱 🦠 💐 🌸 💮 🪷 🏵️ 🌹 🥀 🌺 🌻 🌼 🌷 🪻 🌱 🪴 🌲 🌳 🌴 🌵 🌾 🌿
            ☘️ 🍀 🍁 🍂 🍃 🪹 🪺 🍄 🐚 🪨 🪵 🌍 🌎 🌏 🌐 🌑 🌒 🌓 🌔 🌕 🌖 🌗 🌘 🌙 🌚
            🌛 🌜 ☀️ 🌝 🌞 🪐 ⭐ 🌟 🌠 🌌 ☁️ ⛅ ⛈️ 🌤️ 🌥️ 🌦️ 🌧️ 🌨️ 🌩️ 🌪️ 🌫️ 🌬️ 🌀 🌈
            ☂️ ☔ ⚡ ❄️ ☃️ ⛄ ☄️ 🔥 💧 🌊
            """
        ),

        EmojiCategory.FOOD to parseGrid(
            """
            🍇 🍈 🍉 🍊 🍋 🍋‍🟩 🍌 🍍 🥭 🍎 🍏 🍐 🍑 🍒 🍓 🫐 🥝 🍅 🫒 🥥 🥑 🍆 🥔 🥕
            🌽 🌶️ 🫑 🥒 🥬 🥦 🧄 🧅 🥜 🫘 🌰 🫚 🫛 🍄‍🟫 🍞 🥐 🥖 🫓 🥨 🥯 🥞 🧇 🧀 🍖
            🍗 🥩 🥓 🍔 🍟 🍕 🌭 🥪 🌮 🌯 🫔 🥙 🧆 🥚 🍳 🥘 🍲 🫕 🥣 🥗 🍿 🧈 🧂 🥫
            🍱 🍘 🍙 🍚 🍛 🍜 🍝 🍠 🍢 🍣 🍤 🍥 🥮 🍡 🥟 🥠 🥡 🦀 🦞 🦐 🦑 🦪 🍦 🍧
            🍨 🍩 🍪 🎂 🍰 🧁 🥧 🍫 🍬 🍭 🍮 🍯 🍼 🥛 ☕ 🫖 🍵 🍶 🍾 🍷 🍸 🍹 🍺 🍻
            🥂 🥃 🫗 🥤 🧋 🧃 🧉 🧊 🥢 🍽️ 🍴 🥄 🔪 🫙 🏺
            """
        ),

        EmojiCategory.TRAVEL to parseGrid(
            """
            🌍 🌎 🌏 🌐 🗺️ 🧭 🏔️ ⛰️ 🌋 🗻 🏕️ 🏖️ 🏜️ 🏝️ 🏞️ 🏟️ 🏛️ 🏗️ 🧱 🪨 🪵 🛖 🏘️ 🏚️
            🏠 🏡 🏢 🏣 🏤 🏥 🏦 🏨 🏩 🏪 🏫 🏬 🏭 🏯 🏰 💒 🗼 🗽 ⛪ 🕌 🛕 🕍 ⛩️ 🕋
            ⛲ ⛺ 🌁 🌃 🏙️ 🌄 🌅 🌆 🌇 🌉 ♨️ 🎠 🛝 🎡 🎢 💈 🎪 🚂 🚃 🚄 🚅 🚆 🚇 🚈
            🚉 🚊 🚝 🚞 🚋 🚌 🚍 🚎 🚐 🚑 🚒 🚓 🚔 🚕 🚖 🚗 🚘 🚙 🛻 🚚 🚛 🚜 🏎️ 🏍️
            🛵 🦽 🦼 🛺 🚲 🛴 🛹 🛼 🚏 🛣️ 🛤️ 🛢️ ⛽ 🛞 🚨 🚥 🚦 🛑 🚧 ⚓ 🛟 ⛵ 🛶 🚤
            🛳️ ⛴️ 🛥️ 🚢 ✈️ 🛩️ 🛫 🛬 🪂 💺 🚁 🚟 🚠 🚡 🛰️ 🚀 🛸 🛎️ 🧳 ⌛ ⏳ ⌚ ⏰ ⏱️
            ⏲️ 🕰️ 🕛 🕧 🕐 🕜 🕑 🕝 🕒 🕞 🕓 🕟 🕔 🕠 🕕 🕡 🕖 🕢 🕗 🕣 🕘 🕤 🕙 🕥
            """
        ),

        EmojiCategory.ACTIVITIES to parseGrid(
            """
            🎃 🎄 🎆 🎇 🧨 ✨ 🎈 🎉 🎊 🎋 🎍 🎎 🎏 🎐 🎑 🧧 🎀 🎁 🎗️ 🎟️ 🎫 🎖️ 🏆 🏅
            🥇 🥈 🥉 ⚽ ⚾ 🥎 🏀 🏐 🏈 🏉 🎾 🥏 🎳 🏏 🏑 🏒 🥍 🏓 🏸 🥊 🥋 🥅 ⛳ ⛸️
            🎣 🤿 🎽 🎿 🛷 🥌 🎯 🪀 🪁 🔫 🎱 🔮 🪄 🎮 🕹️ 🎰 🎲 🧩 🧸 🪅 🪩 🪆 ♠️ ♥️
            ♦️ ♣️ ♟️ 🃏 🀄 🎴 🎭 🖼️ 🎨 🧵 🪡 🧶 🪢 🎼 🎵 🎶 🎙️ 🎚️ 🎛️ 🎤 🎧 📻 🎷 🪗
            🎸 🎹 🎺 🎻 🪕 🥁 🪘 🪇 🪈 🎬 🎞️ 📽️ 🎥 📺 📷 📸 📹 📼 🕯️ 📖 📚 ✍️
            """
        ),

        EmojiCategory.OBJECTS to parseGrid(
            """
            👓 🕶️ 🥽 🥼 🦺 👔 👕 👖 🧣 🧤 🧥 🧦 👗 👘 🥻 🩱 🩲 🩳 👙 👚 🪭 👛 👜 👝 🛍️
            🎒 🩴 👞 👟 🥾 🥿 👠 👡 🩰 👢 🪮 👑 👒 🎩 🎓 🧢 🪖 ⛑️ 📿 💄 💍 💎 🔇 🔈 🔉
            🔊 📢 📣 📯 🔔 🔕 📱 📲 ☎️ 📞 📟 📠 🔋 🪫 🔌 💻 🖥️ 🖨️ ⌨️ 🖱️ 🖲️ 💽 💾 💿
            📀 🧮 🎥 🎞️ 📽️ 🎬 📺 📷 📸 📹 📼 🔍 🔎 🕯️ 💡 🔦 🏮 🪔 📔 📕 📖 📗 📘 📙
            📚 📓 📒 📃 📜 📄 📰 🗞️ 📑 🔖 🏷️ 💰 🪙 💴 💵 💶 💷 💸 💳 🧾 💹 ✉️ 📧 📨
            📩 📤 📥 📦 📫 📪 📬 📭 📮 🗳️ ✏️ ✒️ 🖋️ 🖊️ 🖌️ 🖍️ 📝 💼 📁 📂 🗂️ 📅 📆 🗒️
            🗓️ 📇 📈 📉 📊 📋 📌 📍 📎 🖇️ 📏 📐 ✂️ 🗃️ 🗄️ 🗑️ 🔒 🔓 🔏 🔐 🔑 🗝️ 🔨 🪓
            ⛏️ ⚒️ 🛠️ 🗡️ ⚔️ 💣 🪃 🏹 🛡️ 🪚 🔧  screwdriver 🔩 ⚙️ 🗜️ ⚖️ 🦯 🔗 ⛓️ 🪝 🧰 🧲
            🪜 ⚗️ 🧪 🧫 🧬 🔬 🔭 📡 💉 🩸 💊 🩹 🩼 🩺 🩻 🚪 🛗 🪞 🪟 🛏️ 🛋️ 🪑 🚽 🪠 🚿
            🛁 🪤 🪒 🧴 🧷 🧹 🧺 🧻 🪣 🧼 🫧 🪥 🧽 🧯 🛒 🚬 ⚰️ 🪦 ⚱️ 🧿 🪬 🗿 🪧 🪪
            """.replace("screwdriver", "🪛")
        ),

        EmojiCategory.SYMBOLS to parseGrid(
            """
            ❤️‍🔥 ✨ ⚡ 🔥 💥 💫 🌟 ⭐ ✅ ☑️ ✔️ ❌ ❎ ➕ ➖ ➗ ✖️ ♾️ 💲 💱 ™️ ©️ ®️ 〰️
            ➰ ➿ 🔚 🔙 🔛 🔝 🔜 ‼️ ⁉️ ❓ ❔ ❕ ❗ ⭕ 🛑 ⛔ 📛 🚫 💯 💢 ♨️ 🚷 🚯 🚳 🚱
            🔞 📵 🚭 ⬆️ ↗️ ➡️ ↘️ ⬇️ ↙️ ⬅️ ↖️ ↕️ ↔️ ↩️ ↪️ ⤴️ ⤵️ 🔃 🔄 🔙 🔚 🔛 🔜 🔝
            🛐 ⚛️ 🕉️ ✡️ ☸️ ☯️ ✝️ ☦️ ☪️ ☮️ 🕎 🔯 🪯 ♈ ♉ ♊ ♋ ♌ ♍ ♎ ♏ ♐ ♑ ♒ ♓
            ⛎ 🔀 🔁 🔂 ▶️ ⏩ ⏭️ ⏯️ ◀️ ⏪ ⏮️ 🔼 ⏫ 🔽 ⏬ ⏸️ ⏹️ ⏺️ ⏏️ 🎦 🔅 🔆 📶 🛜
            📳 📴 ♀️ ♂️ ⚧️ ✖️ ➕ ➖ ➗ 🟰 ♾️ 0️⃣ 1️⃣ 2️⃣ 3️⃣ 4️⃣ 5️⃣ 6️⃣ 7️⃣ 8️⃣ 9️⃣ 🔟
            🔢 #️⃣ *️⃣ ⏏️ 🅰️ 🆎 🅱️ 🆑 🆒 🆓 ℹ️ 🆔 Ⓜ️ 🆕 🆖 🅾️ 🆗 🅿️ 🆘 🆙 🆚 🈁 🈂️ 🈷️
            🔴 🟠 🟡 🟢 🔵 🟣 🟤 ⚫ ⚪ 🟥 🟧 🟨 🟩 🟦 🟪 🟫 ⬛ ⬜ ◼️ ◻️ ◾ ◽ ▪️ ▫️
            🔶 🔷 🔸 🔹 🔺 🔻 💠 🔘 🔳 🔲 🏁 🚩 🎌 🏴 🏳️ 🏳️‍🌈 🏳️‍⚧️ 🏴‍☠️
            🇧🇩 🇮🇳 🇵🇰 🇱🇰 🇳🇵 🇧🇹 🇲🇻 🇦🇫 🇺🇸 🇬🇧 🇨🇦 🇦🇺 🇳🇿 🇮🇪 🇩🇪 🇫🇷 🇮🇹 🇪🇸 🇵🇹 🇳🇱 🇧🇪 🇨🇭
            🇦🇹 🇸🇪 🇳🇴 🇩🇰 🇫🇮 🇮🇸 🇵🇱 🇨🇿 🇬🇷 🇹🇷 🇸🇦 🇦🇪 🇶🇦 🇰🇼 🇴🇲 🇧🇭 🇪🇬 🇲🇦 🇲🇾 🇸🇬 🇮🇩 🇹🇭
            🇻🇳 🇵🇭 🇯🇵 🇰🇷 🇨🇳 🇹🇼 🇭🇰 🇧🇷 🇲🇽 🇦🇷 🇨🇴 🇨🇱 🇵🇪 🇿🇦 🇳🇬 🇰🇪 🇺🇦 🇮🇱 🇵🇸 🇯🇴 🇱🇧 🇮🇶 🇮🇷
            """
        )
    )

    val totalCount: Int = byCategory.values.sumOf { it.size }
}
