package com.example.data

object EligibilityEngine {

    fun check(scholarship: Scholarship, profile: StudentProfile): EligibilityResult {
        val matched = mutableListOf<String>()
        val missing = mutableListOf<String>()

        // 1. State match
        val stateOk = scholarship.isNational ||
            scholarship.state.equals("All States", ignoreCase = true) ||
            profile.state.equals("All States", ignoreCase = true) ||
            scholarship.state.equals(profile.state, ignoreCase = true)
        if (stateOk) {
            matched += if (scholarship.isNational) "Open to all states" else "Matches ${scholarship.state}"
        } else {
            missing += "Requires ${scholarship.state} residency (yours: ${profile.state})"
        }

        // 2. Category match
        val categoryOk = scholarship.categoryTags.isEmpty() ||
            scholarship.categoryTags.any { it.equals("All", true) || it.equals(profile.category, true) }
        if (categoryOk) {
            matched += "Category ${profile.category} accepted"
        } else {
            missing += "For ${scholarship.categoryTags.joinToString("/")} (yours: ${profile.category})"
        }

        // 3. Income check
        val incomeOk = profile.familyIncome <= scholarship.maxIncome
        val maxIncomeLakhs = formatIncome(scholarship.maxIncome)
        if (incomeOk) {
            matched += "Income within $maxIncomeLakhs limit"
        } else {
            missing += "Family income must be ≤ $maxIncomeLakhs"
        }

        // 4. Education level check
        val eduOk = scholarship.educationLevels.isEmpty() ||
            scholarship.educationLevels.any { it.equals(profile.educationLevel, true) }
        if (eduOk) {
            matched += "Level ${profile.educationLevel} eligible"
        } else {
            missing += "Open to ${scholarship.educationLevels.joinToString(", ")}"
        }

        // 5. Percentage check
        val marksOk = profile.percentage >= scholarship.minPercentage
        if (marksOk) {
            matched += "Marks ${formatPercent(profile.percentage)}% ≥ ${formatPercent(scholarship.minPercentage)}%"
        } else {
            missing += "Requires ${formatPercent(scholarship.minPercentage)}%+ (yours: ${formatPercent(profile.percentage)}%)"
        }

        // 6. Gender check
        val genderOk = scholarship.genderRestriction.equals("All", true) ||
            profile.gender.equals("All", true) ||
            scholarship.genderRestriction.equals(profile.gender, true)
        if (genderOk) {
            if (!scholarship.genderRestriction.equals("All", true)) {
                matched += "Meets ${scholarship.genderRestriction} criterion"
            }
        } else {
            missing += "Open only to ${scholarship.genderRestriction} applicants"
        }

        val totalCriteria = if (scholarship.genderRestriction.equals("All", true)) 5 else 6
        val passedCount = listOf(stateOk, categoryOk, incomeOk, eduOk, marksOk)
            .count { it } + if (!scholarship.genderRestriction.equals("All", true) && genderOk) 1 else 0
        val scorePercent = ((passedCount.toDouble() / totalCriteria) * 100).toInt().coerceIn(0, 100)

        val status = when {
            missing.isEmpty() -> EligibilityStatus.ELIGIBLE
            stateOk && missing.size <= 2 -> EligibilityStatus.PARTIAL
            else -> EligibilityStatus.NOT_ELIGIBLE
        }

        return EligibilityResult(
            status = status,
            matchedPoints = matched,
            missingPoints = missing,
            scorePercent = scorePercent
        )
    }

    fun formatIncome(amount: Long): String {
        return when {
            amount >= 100000L -> {
                val lakhs = amount / 100000.0
                if (lakhs % 1.0 == 0.0) "₹${lakhs.toInt()}L" else String.format(java.util.Locale.US, "₹%.1fL", lakhs)
            }
            amount >= 1000L -> "₹${amount / 1000}K"
            else -> "₹$amount"
        }
    }

    fun formatPercent(value: Double): String {
        return if (value % 1.0 == 0.0) "${value.toInt()}" else String.format(java.util.Locale.US, "%.1f", value)
    }

    fun summarize(scholarships: List<Scholarship>, profile: StudentProfile): EligibilitySummary {
        val eligible = scholarships
            .map { it to check(it, profile) }
            .filter { (_, result) -> result.status == EligibilityStatus.ELIGIBLE }
            .sortedByDescending { (s, _) -> estimateAnnualAmount(s.awardAmount, profile.educationLevel) }

        val total = eligible.sumOf { (s, _) -> estimateAnnualAmount(s.awardAmount, profile.educationLevel) }
        val hasTuitionWaiver = eligible.any { (s, _) ->
            s.awardAmount.contains("tuition", ignoreCase = true) ||
                s.awardAmount.contains("100%", ignoreCase = true)
        }

        val headline = when {
            eligible.isEmpty() -> "₹0"
            total > 0L && hasTuitionWaiver -> "${formatInr(total)}+ / yr & Full Tuition"
            total > 0L -> "${formatInr(total)} / yr"
            hasTuitionWaiver -> "100% Tuition Fee"
            else -> "${eligible.size} Schemes"
        }

        return EligibilitySummary(
            eligibleMatches = eligible,
            totalAnnualInr = total,
            hasFullTuitionWaiver = hasTuitionWaiver,
            headlineAmountText = headline
        )
    }

    fun estimateAnnualAmount(awardText: String, educationLevel: String): Long {
        val lower = awardText.lowercase(java.util.Locale.ROOT)
        // Special handling for dual UG/PG strings like "₹12,000 / yr (UG) · ₹20,000 / yr (PG)"
        val rupeeRegex = Regex("₹\\s*([0-9,]+)")
        val matches = rupeeRegex.findAll(awardText)
            .mapNotNull { it.groupValues[1].replace(",", "").toLongOrNull() }
            .toList()

        if (matches.isEmpty()) return 0L
        return when {
            lower.contains("pg") && lower.contains("ug") && matches.size >= 2 -> {
                if (educationLevel.contains("Post", true) || educationLevel.contains("PhD", true)) matches.last()
                else matches.first()
            }
            lower.contains("/ month") && matches.size == 1 -> matches.first() * 12L
            lower.contains("/ month") && matches.size >= 2 -> matches.maxOrNull() ?: 0L
            else -> matches.maxOrNull() ?: 0L
        }
    }

    fun formatInr(amount: Long): String {
        val digits = amount.toString()
        if (digits.length <= 3) return "₹$digits"
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val grouped = remaining.reversed().chunked(2).joinToString(",").reversed()
        return "₹$grouped,$lastThree"
    }
}
