package com.rainsunkist.vouchermaker.util

// Qty parser သည် eval() မသုံးဘဲ လုံခြုံစွာ တွက်ချက်ပေးသည်
// ပံ့ပိုးသော format များ: 10, 40+50, 30x2, 30*2, 100/2, (10+5)*2
object QtyParser {
    data class Result(val value: Double?, val unit: String = "", val isExpr: Boolean = false)

    fun parse(input: String): Result {
        val raw = toLatinDigits(input).trim()
        // ဂဏန်း/သင်္ကေတ အပိုင်းနှင့် unit အပိုင်းကို ခွဲခြားသည်
        val m = Regex("""^([\d.,\s+\-*xX×/÷()]*[\d)])\s*(.*)$""").find(raw)
            ?: return Result(null, raw, false)
        val expr = m.groupValues[1]
        val unit = m.groupValues[2].trim()
        val isExpr = Regex("""[+\-*xX×/÷()]""").containsMatchIn(expr)
        val value = eval(expr)
        return Result(value, unit, isExpr)
    }

    fun valueOrZero(input: String): Double = parse(input).value ?: parseMoney(input).toDouble()

    // Recursive descent parser: + - -> * / x -> parentheses/number
    private fun eval(expr: String): Double? {
        val s = expr.replace(" ", "").replace(",", "").replace('×', '*').replace('x', '*').replace('X', '*').replace('÷', '/')
        if (s.isBlank()) return null
        val p = Parser(s)
        val v = p.parseExpr() ?: return null
        return if (p.pos == s.length && v.isFinite()) v else null
    }

    private class Parser(private val s: String) {
        var pos: Int = 0

        fun parseExpr(): Double? {
            var v = parseTerm() ?: return null
            while (pos < s.length) {
                val c = s[pos]
                if (c != '+' && c != '-') break
                pos++
                val r = parseTerm() ?: return null
                v = if (c == '+') v + r else v - r
            }
            return v
        }

        private fun parseTerm(): Double? {
            var v = parseFactor() ?: return null
            while (pos < s.length) {
                val c = s[pos]
                if (c != '*' && c != '/') break
                pos++
                val r = parseFactor() ?: return null
                // 0 ဖြင့်စားခြင်းကို ကာကွယ်သည်
                if (c == '/' && r == 0.0) return null
                v = if (c == '*') v * r else v / r
            }
            return v
        }

        private fun parseFactor(): Double? {
            if (pos >= s.length) return null
            // unary +/-
            if (s[pos] == '+') { pos++; return parseFactor() }
            if (s[pos] == '-') { pos++; val v = parseFactor() ?: return null; return -v }
            // parentheses
            if (s[pos] == '(') {
                pos++
                val v = parseExpr() ?: return null
                if (pos >= s.length || s[pos] != ')') return null
                pos++
                return v
            }
            // number
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) return null
            return s.substring(start, pos).toDoubleOrNull()
        }
    }
}
