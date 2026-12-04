package com.example.domain

import java.time.LocalDate
import java.time.Period
import java.util.Locale

object DocumentParser {

    private val bnDigits = "০১২৩৪৫৬৭৮৯"
    private val blankMarkers = Regex("^(n/a|none|null|নেই|পাওয়া যায়নি|পাওয়া যায়নি|-)$", RegexOption.IGNORE_CASE)
    private val idFieldKeyRegex = Regex("নম্বর|নং|no|number|nid|pin|পিন|আইডি|id|phone|মোবাইল|কোড|code|রেজি", RegexOption.IGNORE_CASE)

    fun toEn(s: String?): String {
        if (s.isNullOrEmpty()) return ""
        val sb = StringBuilder(s.length)
        for (ch in s) {
            val idx = bnDigits.indexOf(ch)
            sb.append(if (idx >= 0) ('0' + idx) else ch)
        }
        return sb.toString()
    }

    fun toBn(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            if (ch in '0'..'9') {
                sb.append(bnDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toBn(number: Int): String = toBn(number.toString())

    fun noGapDigits(s: String?): String {
        var v = s.orEmpty()
        val rx = Regex("(\\d)\\s+(\\d)")
        while (rx.containsMatchIn(v)) {
            v = rx.replace(v, "$1$2")
        }
        return v
    }

    fun fmtDate(input: String?): String {
        if (input.isNullOrBlank()) return ""
        var s = toEn(input).trim()
            .replace(Regex("(\\d+)(?:শে|লা|রা|ঠা|ই|st|nd|rd|th)", RegexOption.IGNORE_CASE), "$1")

        val bnMonths = listOf(
            "জানুয়ারি|জানুয়ারি|জানুয়ারী|জানু\\.?" to "01",
            "ফেব্রুয়ারি|ফেব্রুয়ারি|ফেব্রুয়ারী|ফেব্রু\\.?" to "02",
            "মার্চ" to "03",
            "এপ্রিল" to "04",
            "মে" to "05",
            "জুন" to "06",
            "জুলাই" to "07",
            "আগস্ট|আগষ্ট" to "08",
            "সেপ্টেম্বর|সেপ্টে\\.?" to "09",
            "অক্টোবর|অক্টো\\.?" to "10",
            "নভেম্বর|নভে\\.?" to "11",
            "ডিসেম্বর|ডিসে\\.?" to "12"
        )
        for ((pattern, mm) in bnMonths) {
            val rx = Regex("(^|[\\s\\d/\\-.,:])(?:$pattern)(?=$|[\\s\\d/\\-.,:])")
            s = rx.replace(s) { mr -> "${mr.groupValues[1]} M${mm}M " }
        }

        val enMonths = listOf(
            Regex("\\b(?:january|jan)\\.?\\b", RegexOption.IGNORE_CASE) to "01",
            Regex("\\b(?:february|feb)\\.?\\b", RegexOption.IGNORE_CASE) to "02",
            Regex("\\b(?:march|mar)\\.?\\b", RegexOption.IGNORE_CASE) to "03",
            Regex("\\b(?:april|apr)\\.?\\b", RegexOption.IGNORE_CASE) to "04",
            Regex("\\bmay\\b", RegexOption.IGNORE_CASE) to "05",
            Regex("\\b(?:june|jun)\\.?\\b", RegexOption.IGNORE_CASE) to "06",
            Regex("\\b(?:july|jul)\\.?\\b", RegexOption.IGNORE_CASE) to "07",
            Regex("\\b(?:august|aug)\\.?\\b", RegexOption.IGNORE_CASE) to "08",
            Regex("\\b(?:september|sept|sep)\\.?\\b", RegexOption.IGNORE_CASE) to "09",
            Regex("\\b(?:october|oct)\\.?\\b", RegexOption.IGNORE_CASE) to "10",
            Regex("\\b(?:november|nov)\\.?\\b", RegexOption.IGNORE_CASE) to "11",
            Regex("\\b(?:december|dec)\\.?\\b", RegexOption.IGNORE_CASE) to "12"
        )
        for ((rx, mm) in enMonths) {
            s = rx.replace(s, " M${mm}M ")
        }

        s = s.replace(Regex("[,]+"), " ").replace(Regex("\\s+"), " ").trim()
        s = Regex("\\b(\\d{1,2})[\\s/\\-.]+M(\\d{2})M[\\s/\\-.]+(\\d{4})\\b").replace(s) { mr ->
            "${mr.groupValues[1].padStart(2, '0')}/${mr.groupValues[2]}/${mr.groupValues[3]}"
        }
        s = Regex("\\bM(\\d{2})M[\\s/\\-.]+(\\d{1,2})[\\s/\\-.]+(\\d{4})\\b").replace(s) { mr ->
            "${mr.groupValues[2].padStart(2, '0')}/${mr.groupValues[1]}/${mr.groupValues[3]}"
        }
        s = Regex("\\b(\\d{4})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})\\b").replace(s) { mr ->
            "${mr.groupValues[3].padStart(2, '0')}/${mr.groupValues[2].padStart(2, '0')}/${mr.groupValues[1]}"
        }
        s = Regex("\\b(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})\\b").replace(s) { mr ->
            "${mr.groupValues[1].padStart(2, '0')}/${mr.groupValues[2].padStart(2, '0')}/${mr.groupValues[3]}"
        }
        return s.trim()
    }

    fun pickDob(raw: String?, en: String?): String {
        val hasBn = raw.orEmpty().any { it in bnDigits }
        return if (hasBn) raw.orEmpty() else (en?.takeIf { it.isNotBlank() } ?: raw.orEmpty())
    }

    fun pickId(raw: String?, en: String?): String {
        val r = toEn(raw).replace(Regex("\\D"), "")
        val e = toEn(en).replace(Regex("\\D"), "")
        if (e.length == 17 && r.length != 17) return e
        if (r.length == 17 && e.length != 17) return r
        val hasBn = raw.orEmpty().any { it in bnDigits }
        if (hasBn && r.length >= e.length) return r
        return e.ifBlank { r }.ifBlank { en.orEmpty() }.ifBlank { raw.orEmpty() }
    }

    fun calcAge(formattedDob: String): String? {
        val m = Regex("^(\\d{2})/(\\d{2})/(\\d{4})$").matchEntire(formattedDob.trim()) ?: return null
        return try {
            val day = m.groupValues[1].toInt()
            val month = m.groupValues[2].toInt()
            val year = m.groupValues[3].toInt()
            val birth = LocalDate.of(year, month, day)
            val today = LocalDate.now()
            if (birth.isAfter(today)) return null
            val period = Period.between(birth, today)
            "${period.years} Years, ${period.months} Months, ${period.days} Days"
        } catch (_: Exception) {
            null
        }
    }

    fun analyzeDigits(value: String): DigitVerificationInfo? {
        val nums = toEn(value).replace(Regex("\\D"), "")
        val len = nums.length
        if (len == 0) return null
        return when {
            len == 17 -> DigitVerificationInfo(
                statusText = "✅ ১৭ ডিজিট (জন্ম নিবন্ধন)",
                isValid = true,
                groupPreview = "মিলিয়ে নিন: ${nums.substring(0, 4)} • ${nums.substring(4, 6)} • ${nums.substring(6, 11)} • ${nums.substring(11)}"
            )
            len == 10 || len == 13 -> DigitVerificationInfo(
                statusText = "✅ $len ডিজিট (NID)",
                isValid = true,
                groupPreview = if (len == 10) "মিলিয়ে নিন: ${nums.substring(0, 3)} • ${nums.substring(3, 6)} • ${nums.substring(6)}" else null
            )
            else -> DigitVerificationInfo(
                statusText = "⚠️ ${toBn(len)} ডিজিট পাওয়া গেছে (জন্ম নিবন্ধন ১৭ ডিজিট হয়)",
                isValid = false,
                groupPreview = null
            )
        }
    }

    fun orderFields(
        nameBn: String?,
        nameEn: String?,
        fatherBn: String?,
        fatherEn: String?,
        motherBn: String?,
        motherEn: String?,
        dob: String?,
        idNumber: String?,
        extraFields: List<Pair<String, String>>
    ): List<ScanField> {
        fun clean(v: String?): String {
            val t = v.orEmpty().trim()
            return if (t.isEmpty() || blankMarkers.matches(t)) "" else t
        }

        var nb = clean(nameBn)
        var ne = clean(nameEn)
        if (ne.isEmpty() && nb.isNotEmpty()) ne = bn2en(nb)
        if (nb.isEmpty() && ne.isNotEmpty()) nb = en2bn(ne)

        var fb = clean(fatherBn)
        var fe = clean(fatherEn)
        if (fe.isEmpty() && fb.isNotEmpty()) fe = bn2en(fb)
        if (fb.isEmpty() && fe.isNotEmpty()) fb = en2bn(fe)

        var mb = clean(motherBn)
        var me = clean(motherEn)
        if (me.isEmpty() && mb.isNotEmpty()) me = bn2en(mb)
        if (mb.isEmpty() && me.isNotEmpty()) mb = en2bn(me)

        val cd = fmtDate(dob)
        val ci = toEn(idNumber).replace(Regex("\\s+"), "").trim()

        val result = mutableListOf(
            ScanField(key = "১. নিজের নাম (বাংলা)", value = nb, rowType = FieldRowType.PRIMARY),
            ScanField(key = "২. নিজের নাম (English)", value = ne, rowType = FieldRowType.ENGLISH),
            ScanField(key = "৩. বাবার নাম (বাংলা)", value = fb, rowType = FieldRowType.PRIMARY),
            ScanField(key = "৪. বাবার নাম (English)", value = fe, rowType = FieldRowType.ENGLISH),
            ScanField(key = "৫. মাতার নাম (বাংলা)", value = mb, rowType = FieldRowType.PRIMARY),
            ScanField(key = "৬. মাতার নাম (English)", value = me, rowType = FieldRowType.ENGLISH),
            ScanField(key = "৭. জন্ম তারিখ (DD/MM/YYYY)", value = cd, rowType = FieldRowType.PRIMARY, isDob = true),
            ScanField(key = "৮. জন্ম নিবন্ধন / আইডি নম্বর", value = ci, rowType = FieldRowType.PRIMARY, isId = true)
        )

        val age = calcAge(cd)
        if (!age.isNullOrBlank()) {
            result.add(ScanField(key = "৯. বয়স (অটো হিসাব)", value = age, rowType = FieldRowType.PRIMARY))
        }

        val seen = result.mapNotNull { it.value.trim().lowercase(Locale.ROOT).takeIf(String::isNotEmpty) }.toMutableSet()
        for ((rawKey, rawVal) in extraFields) {
            if (rawVal.isBlank()) continue
            val k = rawKey.trim().ifEmpty { "তথ্য" }
            var v = fmtDate(toEn(rawVal.trim()))
            v = if (idFieldKeyRegex.containsMatchIn(k)) {
                v.replace(Regex("\\s+"), "").trim()
            } else {
                noGapDigits(v)
            }
            val norm = v.lowercase(Locale.ROOT).trim()
            if (norm.isEmpty() || !seen.add(norm)) continue
            result.add(ScanField(key = k, value = v, rowType = FieldRowType.DEFAULT))
        }
        return result
    }

    data class OfflineParsedData(
        val isBirthCert: Boolean,
        val nameBn: String,
        val nameEn: String,
        val fatherBn: String,
        val fatherEn: String,
        val motherBn: String,
        val motherEn: String,
        val dob: String,
        val idNumber: String,
        val extraFields: List<Pair<String, String>>
    )

    fun parseOff(raw: String): OfflineParsedData {
        val lines = raw.split(Regex("\\r?\\n")).map { it.trim() }.filter { it.isNotEmpty() }
        val used = mutableSetOf<Int>()
        val isBc = Regex("জন্ম|নিবন্ধন|Birth\\s*Registration", RegexOption.IGNORE_CASE).containsMatchIn(raw)

        var nb = ""
        var ne = ""
        var fb = ""
        var fe = ""
        var mb = ""
        var me = ""
        var dob = ""
        var idNum = ""
        val extra = mutableListOf<Pair<String, String>>()

        data class PatternRule(val target: String, val rx: Regex, val bnOnly: Boolean = false)
        val rules = listOf(
            PatternRule("nb", Regex("^(?:নিবন্ধিত\\s*ব্যক্তির\\s*নাম|নাম)\\s*[:：\\-]?\\s*(.+)$", RegexOption.IGNORE_CASE), bnOnly = true),
            PatternRule("ne", Regex("^(?:Name(?:\\s*of\\s*Child)?)\\s*[:：\\-]?\\s*([A-Za-z.\\s\\-]+)$", RegexOption.IGNORE_CASE)),
            PatternRule("fb", Regex("^(?:পিতা|পিতার\\s*নাম)\\s*[:：\\-]?\\s*(.+)$", RegexOption.IGNORE_CASE), bnOnly = true),
            PatternRule("fe", Regex("^(?:Father(?:'s)?\\s*Name)\\s*[:：\\-]?\\s*([A-Za-z.\\s\\-]+)$", RegexOption.IGNORE_CASE)),
            PatternRule("mb", Regex("^(?:মাতা|মাতার\\s*নাম)\\s*[:：\\-]?\\s*(.+)$", RegexOption.IGNORE_CASE), bnOnly = true),
            PatternRule("me", Regex("^(?:Mother(?:'s)?\\s*Name)\\s*[:：\\-]?\\s*([A-Za-z.\\s\\-]+)$", RegexOption.IGNORE_CASE)),
            PatternRule("dob", Regex("(?:Date\\s*of\\s*Birth|DOB|জন্ম\\s*তারিখ)\\s*[:：\\-]?\\s*(.+)$", RegexOption.IGNORE_CASE)),
            PatternRule("id", Regex("(?:Birth\\s*Registration\\s*(?:No|Number)|জন্ম\\s*নিবন্ধন\\s*(?:নং|নম্বর)|নিবন্ধন\\s*নং|ID\\s*NO|NID\\s*No\\.?|আইডি\\s*নং)\\s*[:：\\-]?\\s*([0-9০-৯\\s\\-]{8,30})", RegexOption.IGNORE_CASE))
        )

        val asciiOnly = Regex("^[A-Za-z.\\s]+$")
        lines.forEachIndexed { idx, line ->
            for (rule in rules) {
                val m = rule.rx.find(line)
                if (m != null && m.groupValues[1].isNotBlank()) {
                    val value = m.groupValues[1].trim()
                    if (rule.bnOnly && asciiOnly.matches(value)) continue
                    val assigned = when (rule.target) {
                        "nb" -> if (nb.isEmpty()) { nb = value; true } else false
                        "ne" -> if (ne.isEmpty()) { ne = value; true } else false
                        "fb" -> if (fb.isEmpty()) { fb = value; true } else false
                        "fe" -> if (fe.isEmpty()) { fe = value; true } else false
                        "mb" -> if (mb.isEmpty()) { mb = value; true } else false
                        "me" -> if (me.isEmpty()) { me = value; true } else false
                        "dob" -> if (dob.isEmpty()) { dob = value; true } else false
                        "id" -> if (idNum.isEmpty()) { idNum = value; true } else false
                        else -> false
                    }
                    if (assigned) {
                        used.add(idx)
                        break
                    }
                }
            }
        }

        if (idNum.isEmpty()) {
            val m = Regex("\\b(\\d{17}|\\d{13}|\\d{10})\\b").find(noGapDigits(toEn(raw)))
            if (m != null) idNum = m.groupValues[1]
        }

        var counter = 1
        lines.forEachIndexed { idx, line ->
            if (idx !in used && line.length > 1) {
                extra.add("তথ্য ${toBn(counter++)}" to noGapDigits(fmtDate(toEn(line))))
            }
        }

        return OfflineParsedData(
            isBirthCert = isBc,
            nameBn = nb,
            nameEn = ne,
            fatherBn = fb,
            fatherEn = fe,
            motherBn = mb,
            motherEn = me,
            dob = dob,
            idNumber = idNum,
            extraFields = extra
        )
    }

    fun bn2en(t: String): String {
        val dc = mapOf(
            "মোঃ" to "Md.", "মো:" to "Md.", "মো." to "Md.", "মুহাম্মদ" to "Muhammad", "মোহাম্মদ" to "Mohammad",
            "মোসাঃ" to "Mst.", "মোছাঃ" to "Mst.", "মোসাম্মৎ" to "Mst.", "শেখ" to "Sheikh",
            "সৈয়দ" to "Syed", "সৈয়দ" to "Syed", "কাজী" to "Kazi", "খান" to "Khan",
            "চৌধুরী" to "Chowdhury", "সরকার" to "Sarker", "মন্ডল" to "Mondal", "মণ্ডল" to "Mondal",
            "বিশ্বাস" to "Biswas", "আহমেদ" to "Ahmed", "আহম্মেদ" to "Ahmed", "রহমান" to "Rahman",
            "রহিম" to "Rahim", "করিম" to "Karim", "ইসলাম" to "Islam", "হোসেন" to "Hossain",
            "হোসাইন" to "Hossain", "হাসান" to "Hasan", "আলী" to "Ali", "আলি" to "Ali",
            "উদ্দিন" to "Uddin", "উদ্দীন" to "Uddin", "আক্তার" to "Akter", "খাতুন" to "Khatun",
            "বেগম" to "Begum", "বিবি" to "Bibi", "জাহান" to "Jahan", "পারভীন" to "Parvin",
            "সুলতানা" to "Sultana", "আকাশ" to "Akash", "মিয়া" to "Mia", "মিয়া" to "Mia",
            "হক" to "Haque", "তালুকদার" to "Talukder", "মজুমদার" to "Majumder", "মোল্লা" to "Molla",
            "গাজী" to "Gazi", "দাস" to "Das", "রায়" to "Roy", "রায়" to "Roy",
            "সাহা" to "Saha", "ঘোষ" to "Ghosh", "আব্দুল" to "Abdul", "আবদুল" to "Abdul",
            "আব্দুল্লাহ" to "Abdullah", "আবুল" to "Abul", "নূর" to "Nur", "নুর" to "Nur",
            "রফিকুল" to "Rafiqul", "আমিন" to "Amin", "আলম" to "Alam", "সুমাইয়া" to "Sumaiya",
            "নুসরাত" to "Nusrat", "ফাতেমা" to "Fatema", "সাকিব" to "Sakib", "রাকিব" to "Rakib"
        )
        val co = mapOf(
            "ক" to "k", "খ" to "kh", "গ" to "g", "ঘ" to "gh", "ঙ" to "ng",
            "চ" to "ch", "ছ" to "chh", "জ" to "j", "ঝ" to "jh", "ঞ" to "n",
            "ট" to "t", "ঠ" to "th", "ড" to "d", "ঢ" to "dh", "ণ" to "n",
            "ত" to "t", "থ" to "th", "দ" to "d", "ধ" to "dh", "ন" to "n",
            "প" to "p", "ফ" to "f", "ব" to "b", "ভ" to "bh", "ম" to "m",
            "য" to "j", "র" to "r", "ল" to "l", "শ" to "sh", "ষ" to "sh",
            "স" to "s", "হ" to "h", "ড়" to "r", "ঢ়" to "rh", "য়" to "y",
            "ৎ" to "t", "ং" to "ng", "ঃ" to "h", "ঁ" to ""
        )
        val vo = mapOf(
            "অ" to "o", "আ" to "a", "ই" to "i", "ঈ" to "i", "উ" to "u", "ঊ" to "u",
            "ঋ" to "ri", "এ" to "e", "ঐ" to "oi", "ও" to "o", "ঔ" to "ou"
        )
        val ka = mapOf(
            "া" to "a", "ি" to "i", "ী" to "i", "ু" to "u", "ূ" to "u",
            "ৃ" to "ri", "ে" to "e", "ৈ" to "oi", "ো" to "o", "ৌ" to "ou"
        )
        val asciiRegex = Regex("^[A-Za-z.\\-]+$")
        return t.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ") { w ->
            dc[w]?.let { return@joinToString it }
            if (asciiRegex.matches(w)) return@joinToString w
            val o = StringBuilder()
            val cs = w.toCharArray().map { it.toString() }
            var i = 0
            while (i < cs.size) {
                val c = cs[i]
                val n = cs.getOrNull(i + 1)
                when {
                    vo.containsKey(c) -> o.append(vo[c])
                    co.containsKey(c) -> {
                        if (n == "্") {
                            o.append(co[c])
                            i++
                        } else if (n != null && ka.containsKey(n)) {
                            o.append(co[c]).append(ka[n])
                            i++
                        } else {
                            o.append(co[c])
                            if (i < cs.size - 1 && n != null && co.containsKey(n) && c != "ং" && c != "ৎ") {
                                o.append("a")
                            }
                        }
                    }
                    ka.containsKey(c) -> o.append(ka[c])
                    else -> o.append(c)
                }
                i++
            }
            val built = o.toString()
            if (built.isNotEmpty()) built.replaceFirstChar { it.uppercaseChar() } else w
        }
    }

    fun en2bn(t: String): String {
        val dc = mapOf(
            "md." to "মোঃ", "md" to "মোঃ", "mohammad" to "মোহাম্মদ", "muhammad" to "মুহাম্মদ",
            "mst." to "মোসাঃ", "mst" to "মোসাঃ", "mosammat" to "মোসাম্মৎ", "sheikh" to "শেখ",
            "syed" to "সৈয়দ", "kazi" to "কাজী", "khan" to "খান", "chowdhury" to "চৌধুরী",
            "sarker" to "সরকার", "sarkar" to "সরকার", "mondal" to "মন্ডল", "biswas" to "বিশ্বাস",
            "ahmed" to "আহমেদ", "ahmad" to "আহমদ", "rahman" to "রহমান", "rahim" to "রহিম",
            "karim" to "করিম", "islam" to "ইসলাম", "hossain" to "হোসেন", "hussain" to "হুসেন",
            "hasan" to "হাসান", "hassan" to "হাসান", "ali" to "আলী", "uddin" to "উদ্দিন",
            "akter" to "আক্তার", "akhtar" to "আখতার", "khatun" to "খাতুন", "begum" to "বেগম",
            "bibi" to "বিবি", "jahan" to "জাহান", "parvin" to "পারভীন", "parveen" to "পারভীন",
            "sultana" to "সুলতানা", "akash" to "আকাশ", "mia" to "মিয়া", "miah" to "মিয়া",
            "haque" to "হক", "talukder" to "তালুকদার", "majumder" to "মজুমদার", "molla" to "মোল্লা",
            "mollah" to "মোল্লা", "gazi" to "গাজী", "das" to "দাস", "roy" to "রায়",
            "saha" to "সাহা", "ghosh" to "ঘোষ", "abdul" to "আব্দুল", "abdullah" to "আব্দুল্লাহ",
            "abul" to "আবুল", "nur" to "নূর", "babul" to "বাবুল", "tasin" to "তাসিন",
            "nilufa" to "নিলুফা", "nilufar" to "নিলুফার", "alam" to "আলম", "amin" to "আমিন",
            "sakib" to "সাকিব", "rakib" to "রাকিব", "fatema" to "ফাতেমা", "sumaiya" to "সুমাইয়া",
            "nusrat" to "নুসরাত"
        )
        val con = listOf(
            "chh" to "ছ", "sh" to "শ", "ch" to "চ", "kh" to "খ", "gh" to "ঘ", "jh" to "ঝ",
            "th" to "থ", "dh" to "ধ", "ph" to "ফ", "bh" to "ভ", "ng" to "ং",
            "k" to "ক", "g" to "গ", "c" to "ক", "j" to "জ", "t" to "ত", "d" to "দ",
            "n" to "ন", "p" to "প", "f" to "ফ", "b" to "ব", "m" to "ম", "r" to "র",
            "l" to "ল", "s" to "স", "h" to "হ", "y" to "ইয়", "v" to "ভ", "w" to "ওয়",
            "z" to "জ", "q" to "ক"
        )
        val vow = listOf(
            "oo" to "ু", "ee" to "ী", "aa" to "া", "ai" to "াই", "oi" to "ৈ", "ou" to "ৌ",
            "au" to "ৌ", "a" to "া", "i" to "ি", "u" to "ু", "e" to "ে", "o" to "ো"
        )
        val ivw = listOf(
            "oo" to "উ", "ee" to "ঈ", "aa" to "আ", "ai" to "আই", "oi" to "ঐ", "ou" to "ঔ",
            "a" to "আ", "i" to "ই", "u" to "উ", "e" to "এ", "o" to "ও"
        )
        val nonAscii = Regex("[^\\x00-\\x7F]")
        return t.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ") { w ->
            val lw = w.lowercase(Locale.ROOT)
            dc[lw]?.let { return@joinToString it }
            if (nonAscii.containsMatchIn(w)) return@joinToString w
            val s = lw.replace(Regex("[^a-z]"), "")
            val out = StringBuilder()
            var i = 0
            while (i < s.length) {
                if (i == 0) {
                    val m = ivw.firstOrNull { s.startsWith(it.first, i) }
                    if (m != null) {
                        out.append(m.second)
                        i += m.first.length
                        continue
                    }
                }
                val mc = con.firstOrNull { s.startsWith(it.first, i) }
                if (mc != null) {
                    out.append(mc.second)
                    i += mc.first.length
                    val mv = vow.firstOrNull { s.startsWith(it.first, i) }
                    if (mv != null) {
                        out.append(mv.second)
                        i += mv.first.length
                    }
                    continue
                }
                val mv = vow.firstOrNull { s.startsWith(it.first, i) }
                if (mv != null) {
                    out.append(mv.second)
                    i += mv.first.length
                    continue
                }
                i++
            }
            out.toString().ifEmpty { w }
        }
    }
}
