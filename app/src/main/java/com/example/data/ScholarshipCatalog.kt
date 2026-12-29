package com.example.data

object ScholarshipCatalog {

    val builtInScholarships: List<Scholarship> = listOf(
        // ANDHRA PRADESH
        Scholarship(
            id = "ap_vidya_deevena",
            title = "Post-Matric Tuition Fee Reimbursement (Vidya Deevena)",
            provider = "AP Social Welfare Department",
            state = "Andhra Pradesh",
            categoryTags = listOf("SC", "ST", "OBC", "EWS", "Minority"),
            educationLevels = listOf("Class 11–12 / Intermediate", "Diploma / Polytechnic", "Undergraduate", "Postgraduate"),
            maxIncome = 250000L,
            minPercentage = 50.0,
            awardAmount = "100% Tuition Fee Reimbursement",
            deadline = "31 Jan 2027",
            applyUrl = "https://jnanabhumi.ap.gov.in",
            applyWhere = "JnanaBhumi Portal & Village/Ward Secretariat",
            applySteps = listOf(
                "Complete biometric e-KYC at your nearest Village or Ward Secretariat.",
                "Ask your college scholarship desk to verify attendance (minimum 75%) and admission details.",
                "Submit or confirm the application on JnanaBhumi portal using student Aadhaar-linked mobile OTP.",
                "Track sanction & quarterly release to the mother's bank account."
            ),
            requiredDocuments = listOf(
                "Income Certificate (latest Rice Card or MeeSeva)",
                "Caste Certificate (Integrated)",
                "Bonafide & Study Certificate",
                "Previous Year Marks Memo",
                "College Fee Structure / Admission Receipt",
                "Mother's Bank Passbook (NPCI Aadhaar-seeded)",
                "Passport Size Photograph",
                "Student Aadhaar Card"
            ),
            summary = "Full tuition fee reimbursement for economically weaker students pursuing ITI, Polytechnic, Degree, Engineering, Pharmacy, or PG courses in Andhra Pradesh."
        ),
        Scholarship(
            id = "ap_vasathi_deevena",
            title = "Hostel & Mess Support (Vasathi Deevena)",
            provider = "AP Backward Classes Welfare Dept.",
            state = "Andhra Pradesh",
            categoryTags = listOf("SC", "ST", "OBC", "EWS", "Minority"),
            educationLevels = listOf("Diploma / Polytechnic", "Undergraduate", "Postgraduate"),
            maxIncome = 250000L,
            minPercentage = 50.0,
            awardAmount = "₹10,000 – ₹20,000 / year",
            deadline = "15 Feb 2027",
            applyUrl = "https://jnanabhumi.ap.gov.in",
            applyWhere = "JnanaBhumi Portal via College Login",
            applySteps = listOf(
                "Verify active admission and 75% attendance in your college.",
                "Confirm Aadhaar-NPCI bank seeding at the Secretariat.",
                "Submit supporting hostel/maintenance declaration via JnanaBhumi.",
                "Receive annual assistance in two installments."
            ),
            requiredDocuments = listOf(
                "Income Certificate / Rice Card",
                "Caste Certificate",
                "Hostel Residence or Bonafide Certificate",
                "Previous Exam Marks Memo",
                "Mother's Bank Passbook Copy",
                "Student Aadhaar Card"
            ),
            summary = "Annual maintenance stipend covering hostel, mess, and study expenses (₹10k for ITI, ₹15k for Polytechnic, ₹20k for Degree/PG)."
        ),

        // TELANGANA
        Scholarship(
            id = "ts_epass_postmatric",
            title = "Telangana ePASS Post-Matric Scholarship",
            provider = "Telangana Welfare Departments",
            state = "Telangana",
            categoryTags = listOf("SC", "ST", "OBC", "EWS", "Minority"),
            educationLevels = listOf("Class 11–12 / Intermediate", "Diploma / Polytechnic", "Undergraduate", "Postgraduate"),
            maxIncome = 200000L,
            minPercentage = 50.0,
            awardAmount = "Tuition Fee + Maintenance Allowance",
            deadline = "28 Feb 2027",
            applyUrl = "https://telanganaepass.cgg.gov.in",
            applyWhere = "Telangana ePASS Official Portal",
            applySteps = listOf(
                "Visit telanganaepass.cgg.gov.in and choose Fresh or Renewal registration.",
                "Enter SSC hall ticket, Aadhaar number, and MeeSeva income certificate number.",
                "Upload scanned PDF copies of marks memo, bonafide, and bank passbook.",
                "Print the application acknowledgment and submit it to your college principal."
            ),
            requiredDocuments = listOf(
                "SSC / 10th Marks Memo",
                "MeeSeva Income Certificate",
                "Caste Certificate (MeeSeva)",
                "Bonafide Certificates (last 7 years)",
                "Bank Passbook Front Page",
                "Transfer Certificate (TC)",
                "Passport Size Photo",
                "Student Aadhaar Card"
            ),
            summary = "State scholarship covering tuition fee reimbursement (RTF) and monthly maintenance allowance (MTF) for eligible students across Telangana."
        ),

        // MAHARASHTRA
        Scholarship(
            id = "mh_mahadbt_postmatric",
            title = "MahaDBT Post-Matric Scholarship Scheme",
            provider = "Government of Maharashtra",
            state = "Maharashtra",
            categoryTags = listOf("SC", "ST", "OBC", "EWS"),
            educationLevels = listOf("Class 11–12 / Intermediate", "Diploma / Polytechnic", "Undergraduate", "Postgraduate"),
            maxIncome = 250000L,
            minPercentage = 50.0,
            awardAmount = "Up to 100% Tuition & Exam Fees",
            deadline = "31 Mar 2027",
            applyUrl = "https://mahadbt.maharashtra.gov.in",
            applyWhere = "Aaple Sarkar MahaDBT Portal",
            applySteps = listOf(
                "Create a student profile on mahadbt.maharashtra.gov.in with Aadhaar OTP.",
                "Fill personal, address, income, caste, and academic details (use Voice AI here to prepare!).",
                "Upload mandatory certificates and apply under the matched department scheme.",
                "Submit hard copy printout if requested by your institute clerk."
            ),
            requiredDocuments = listOf(
                "Maharashtra Domicile Certificate",
                "Income Certificate (Tahsildar)",
                "Caste Certificate & Validity",
                "Previous Year Marksheet",
                "CAP Allotment / Fee Receipt",
                "Ration Card",
                "Bank Passbook (Aadhaar-linked)",
                "Leaving / Transfer Certificate"
            ),
            summary = "Unified state DBT portal delivering tuition, exam, and maintenance fee reimbursement for Maharashtra students."
        ),
        Scholarship(
            id = "mh_rajarshi_shahu",
            title = "Rajarshi Chhatrapati Shahu Maharaj Tuition Fee Scheme",
            provider = "DTE Maharashtra",
            state = "Maharashtra",
            categoryTags = listOf("General", "EWS"),
            educationLevels = listOf("Diploma / Polytechnic", "Undergraduate", "Postgraduate"),
            maxIncome = 800000L,
            minPercentage = 50.0,
            awardAmount = "50% Tuition & Exam Fee Waiver",
            deadline = "31 Mar 2027",
            applyUrl = "https://mahadbt.maharashtra.gov.in",
            applyWhere = "MahaDBT Portal (DTE Section)",
            applySteps = listOf(
                "Register on MahaDBT and link your Aadhaar-seeded bank account.",
                "Verify CAP admission seat details and income certificate.",
                "Apply under Directorate of Technical Education → Shahu Maharaj EBC Scheme."
            ),
            requiredDocuments = listOf(
                "Domicile Certificate",
                "Family Income Certificate (under ₹8L)",
                "CAP Allotment Letter",
                "Previous Marksheet",
                "Gap Certificate (if applicable)",
                "Bank Passbook"
            ),
            summary = "Economically Backward Class (EBC) tuition fee waiver supporting professional degree and diploma students from families earning up to ₹8 lakh/year."
        ),

        // KARNATAKA
        Scholarship(
            id = "ka_ssp_postmatric",
            title = "Karnataka SSP Post-Matric Scholarship",
            provider = "Govt. of Karnataka (e-Governance)",
            state = "Karnataka",
            categoryTags = listOf("SC", "ST", "OBC", "EWS", "Minority"),
            educationLevels = listOf("Class 11–12 / Intermediate", "Diploma / Polytechnic", "Undergraduate", "Postgraduate"),
            maxIncome = 250000L,
            minPercentage = 50.0,
            awardAmount = "Fee Reimbursement + Vidyasiri Stipend",
            deadline = "20 Feb 2027",
            applyUrl = "https://ssp.postmatric.karnataka.gov.in",
            applyWhere = "State Scholarship Portal (SSP Karnataka)",
            applySteps = listOf(
                "Create an SSP ID using Aadhaar e-KYC and student SATS/university registration number.",
                "Enter RD numbers for Caste and Income certificates for instant automatic verification.",
                "Add hostel or college fee details and submit online before the closing date."
            ),
            requiredDocuments = listOf(
                "Caste & Income Certificate (with RD Number)",
                "Student Aadhaar Card",
                "College Registration / SATS Number",
                "Previous Exam Marksheet",
                "Fee Receipt",
                "Bank Passbook (Aadhaar-seeded)",
                "e-Attestation Number (if studying outside state)"
            ),
            summary = "Direct Benefit Transfer scholarship providing fee concession and ₹1,500/month Vidyasiri food & accommodation aid."
        ),

        // TAMIL NADU
        Scholarship(
            id = "tn_pudhumai_penn",
            title = "Pudhumai Penn & Tamizh Pudhalvan Scheme",
            provider = "Govt. of Tamil Nadu",
            state = "Tamil Nadu",
            categoryTags = listOf("General", "OBC", "SC", "ST", "EWS", "Minority"),
            educationLevels = listOf("Diploma / Polytechnic", "Undergraduate"),
            maxIncome = 1000000L,
            minPercentage = 50.0,
            awardAmount = "₹1,000 / month (₹12,000 / year)",
            deadline = "31 Jan 2027",
            applyUrl = "https://www.pudhumaipenn.tn.gov.in",
            applyWhere = "College Nodal Officer / EMIS Portal",
            applySteps = listOf(
                "Confirm Classes 6–12 schooling records from Tamil Nadu government schools in EMIS.",
                "Approach your college nodal officer to submit bank account and Aadhaar verification.",
                "Receive ₹1,000 monthly DBT directly into your student bank account."
            ),
            requiredDocuments = listOf(
                "Class 6–12 School Study Certificate / EMIS ID",
                "College Bonafide Certificate",
                "Student Bank Passbook",
                "Student Aadhaar Card",
                "12th Marksheet"
            ),
            summary = "Monthly ₹1,000 financial encouragement for government-school alumni pursuing diploma, degree, or vocational higher education in Tamil Nadu."
        ),

        // KERALA
        Scholarship(
            id = "kl_egrantz",
            title = "Kerala e-Grantz 3.0 Post-Matric Aid",
            provider = "SC/ST/OBC Development Dept., Kerala",
            state = "Kerala",
            categoryTags = listOf("SC", "ST", "OBC", "EWS"),
            educationLevels = listOf("Class 11–12 / Intermediate", "Diploma / Polytechnic", "Undergraduate", "Postgraduate"),
            maxIncome = 100000L,
            minPercentage = 45.0,
            awardAmount = "Full Tuition + Lump Sum & Hostel Stipend",
            deadline = "10 Feb 2027",
            applyUrl = "https://egrantz.kerala.gov.in",
            applyWhere = "e-Grantz 3.0 Official Portal",
            applySteps = listOf(
                "Create a one-time registration on egrantz.kerala.gov.in using Aadhaar.",
                "Select your institution and course, then enter income and community details.",
                "Upload certificates and track approval by your college and district welfare officer."
            ),
            requiredDocuments = listOf(
                "Income Certificate (Village Office)",
                "Community / Caste Certificate",
                "SSLC & Plus Two Marklists",
                "Aadhaar-linked Bank Passbook",
                "Admission / Allotment Memo",
                "Hostel Certificate (if applicable)"
            ),
            summary = "Comprehensive fee exemption, lump-sum book grant, and monthly stipend for Kerala students across higher secondary, UG, and PG streams."
        ),

        // UTTAR PRADESH
        Scholarship(
            id = "up_scholarship_postmatric",
            title = "UP Post-Matric Scholarship & Fee Reimbursement",
            provider = "Social Welfare Dept., Uttar Pradesh",
            state = "Uttar Pradesh",
            categoryTags = listOf("General", "OBC", "SC", "ST", "EWS", "Minority"),
            educationLevels = listOf("Class 11–12 / Intermediate", "Diploma / Polytechnic", "Undergraduate", "Postgraduate"),
            maxIncome = 250000L,
            minPercentage = 50.0,
            awardAmount = "Up to ₹50,000 + Maintenance Allowance",
            deadline = "31 Jan 2027",
            applyUrl = "https://scholarship.up.gov.in",
            applyWhere = "UP Scholarship Portal & Institute Desk",
            applySteps = listOf(
                "Generate OTR and complete registration at scholarship.up.gov.in.",
                "Authenticate Aadhaar and verify UP e-District income and caste certificate numbers.",
                "Print the locked final application form and submit it with photocopies to your college."
            ),
            requiredDocuments = listOf(
                "e-District Income Certificate",
                "Caste Certificate (if applicable)",
                "Domicile Certificate",
                "Last Passed Exam Marksheet",
                "College Fee Receipt (Annual Non-Refundable)",
                "University Enrollment Number",
                "Bank Passbook (UP branch, NPCI seeded)",
                "Passport Size Photograph"
            ),
            summary = "Annual state tuition fee reimbursement and scholarship support for UP resident students across Class 11–12, UG, PG, and technical courses."
        ),

        // WEST BENGAL
        Scholarship(
            id = "wb_svmcm",
            title = "Swami Vivekananda Merit-cum-Means (SVMCM)",
            provider = "Higher Education Dept., West Bengal",
            state = "West Bengal",
            categoryTags = listOf("General", "OBC", "SC", "ST", "EWS", "Minority"),
            educationLevels = listOf("Class 11–12 / Intermediate", "Diploma / Polytechnic", "Undergraduate", "Postgraduate"),
            maxIncome = 250000L,
            minPercentage = 60.0,
            awardAmount = "₹12,000 – ₹60,000 / year",
            deadline = "15 Feb 2027",
            applyUrl = "https://svmcm.wbhed.gov.in",
            applyWhere = "SVMCM Official Portal",
            applySteps = listOf(
                "Register online at svmcm.wbhed.gov.in under Fresh or Renewal category.",
                "Upload marksheets, income certificate from authorized officer, and admission receipt.",
                "Get the application forwarded by your Head of Institution."
            ),
            requiredDocuments = listOf(
                "Madhyamik / HS / Last Exam Marksheet (60%+)",
                "Admission Fee Receipt",
                "Family Income Certificate (BDO/SDO/Group-A Officer)",
                "Domicile Proof (Ration Card / Voter ID / Aadhaar)",
                "Bank Passbook First Page"
            ),
            summary = "Merit-cum-means scholarship granting ₹1,000–₹5,000 per month to meritorious West Bengal students pursuing higher studies."
        ),

        // NATIONAL / ALL STATES
        Scholarship(
            id = "nsp_central_sector",
            title = "Central Sector Scheme of Scholarship (NSP)",
            provider = "Ministry of Education, Govt. of India",
            state = "All States",
            categoryTags = listOf("General", "OBC", "SC", "ST", "EWS", "Minority"),
            educationLevels = listOf("Undergraduate", "Postgraduate"),
            maxIncome = 450000L,
            minPercentage = 80.0,
            awardAmount = "₹12,000 / yr (UG) · ₹20,000 / yr (PG)",
            deadline = "31 Jan 2027",
            applyUrl = "https://scholarships.gov.in",
            applyWhere = "National Scholarship Portal (NSP) with OTR",
            applySteps = listOf(
                "Complete One-Time Registration (OTR) on NSP using Aadhaar Face Auth.",
                "Select Central Sector Scheme for College and University Students.",
                "Fill roll number, 12th board percentile, bank IFSC, and college AISHE code.",
                "Submit and notify your institute nodal officer for Level-1 verification."
            ),
            requiredDocuments = listOf(
                "Class 12 Marksheet (Top 20th percentile)",
                "Family Income Certificate (below ₹4.5L)",
                "Bonafide Certificate with AISHE Code",
                "Bank Passbook (Aadhaar-seeded DBT)",
                "Category Certificate (if applicable)",
                "Student Aadhaar Card"
            ),
            summary = "Flagship national merit scholarship for top 20th percentile Class 12 graduates pursuing regular undergraduate and postgraduate degrees.",
            isNational = true
        ),
        Scholarship(
            id = "aicte_pragati_girls",
            title = "AICTE Pragati Scholarship for Girls",
            provider = "AICTE, Government of India",
            state = "All States",
            categoryTags = listOf("General", "OBC", "SC", "ST", "EWS", "Minority"),
            educationLevels = listOf("Diploma / Polytechnic", "Undergraduate"),
            maxIncome = 800000L,
            minPercentage = 50.0,
            awardAmount = "₹50,000 / year",
            deadline = "28 Feb 2027",
            applyUrl = "https://scholarships.gov.in",
            applyWhere = "National Scholarship Portal (AICTE Section)",
            applySteps = listOf(
                "Complete OTR on scholarships.gov.in and select AICTE Pragati Scheme.",
                "Verify admission in an AICTE-approved technical diploma or degree first year.",
                "Upload tuition receipt, income proof, and bank passbook."
            ),
            requiredDocuments = listOf(
                "10th & 12th / ITI Marksheets",
                "Admission Letter to Technical Course",
                "Family Income Certificate (below ₹8L)",
                "Tuition Fee Receipt",
                "Student Bank Passbook",
                "Passport Size Photograph",
                "Student Aadhaar Card"
            ),
            genderRestriction = "Female",
            summary = "Dedicated ₹50,000/year grant empowering young women admitted to AICTE-approved technical degree or diploma programs across India.",
            isNational = true
        ),
        Scholarship(
            id = "nsp_nmms_school",
            title = "National Means-cum-Merit Scholarship (NMMS)",
            provider = "Dept. of School Education & Literacy",
            state = "All States",
            categoryTags = listOf("General", "OBC", "SC", "ST", "EWS", "Minority"),
            educationLevels = listOf("Class 9–10", "Class 11–12 / Intermediate"),
            maxIncome = 350000L,
            minPercentage = 55.0,
            awardAmount = "₹12,000 / year (₹1,000 / month)",
            deadline = "31 Jan 2027",
            applyUrl = "https://scholarships.gov.in",
            applyWhere = "State Exam Cell & NSP Portal",
            applySteps = listOf(
                "Qualify your state's NMMS MAT & SAT written examination.",
                "Register on National Scholarship Portal (NSP) with school UDISE code.",
                "Submit income proof and passbook for Headmaster verification."
            ),
            requiredDocuments = listOf(
                "Class 8 / Previous Exam Marksheet (55%+)",
                "NMMS Selection Certificate",
                "Family Income Certificate (below ₹3.5L)",
                "School Bonafide Certificate",
                "Student Bank Passbook",
                "Student Aadhaar Card"
            ),
            summary = "Prevents meritorious Class 9–12 students from dropping out of government and aided schools with ₹12,000 annual DBT support.",
            isNational = true
        )
    )

    /** Curated templates used when the user triggers "Check for New State Scheme Alert" to demonstrate live discovery + notification + voice briefing. */
    val incomingNewSchemes: List<Scholarship> = listOf(
        Scholarship(
            id = "new_state_stem_2027",
            title = "Chief Minister Digital & AI Innovators Fellowship",
            provider = "State Department of Higher Education",
            state = "Andhra Pradesh",
            categoryTags = listOf("General", "OBC", "SC", "ST", "EWS", "Minority"),
            educationLevels = listOf("Undergraduate", "Postgraduate", "Diploma / Polytechnic"),
            maxIncome = 600000L,
            minPercentage = 70.0,
            awardAmount = "₹36,000 / year + Laptop Grant",
            deadline = "30 Apr 2027",
            applyUrl = "https://scholarships.gov.in",
            applyWhere = "State Higher Education Portal & College Nodal Desk",
            applySteps = listOf(
                "Check eligibility and complete student profile in Vidya Sahayak AI.",
                "Use the Voice Agent to auto-fill your application form with academic & bank details.",
                "Upload signed bonafide, income proof, and project abstract on the state portal."
            ),
            requiredDocuments = listOf(
                "Income Certificate (under ₹6L)",
                "College Bonafide Certificate",
                "Latest Semester Marksheet (70%+)",
                "Student Aadhaar Card",
                "Bank Passbook (DBT Linked)",
                "Brief Statement of Interest (1 page)"
            ),
            summary = "Newly announced state fellowship supporting students pursuing computer science, AI, robotics, and green-tech projects.",
            newlyAdded = true
        ),
        Scholarship(
            id = "new_rural_girls_2027",
            title = "State Rural Girls Higher Studies Incentive",
            provider = "State Women & Child Welfare Dept.",
            state = "Telangana",
            categoryTags = listOf("General", "OBC", "SC", "ST", "EWS", "Minority"),
            educationLevels = listOf("Class 11–12 / Intermediate", "Undergraduate"),
            maxIncome = 400000L,
            minPercentage = 60.0,
            awardAmount = "₹18,000 / year",
            deadline = "15 May 2027",
            applyUrl = "https://telanganaepass.cgg.gov.in",
            applyWhere = "State Scholarship Portal (ePASS / District Welfare Office)",
            applySteps = listOf(
                "Verify rural schooling certificate from your school headmaster.",
                "Prepare income proof and student bank passbook.",
                "Submit online and get confirmation from your college desk."
            ),
            requiredDocuments = listOf(
                "Rural Residence / Study Certificate",
                "Family Income Certificate (under ₹4L)",
                "Previous Exam Marksheet (60%+)",
                "Student Bank Passbook",
                "Student Aadhaar Card"
            ),
            genderRestriction = "Female",
            summary = "Newly launched incentive helping rural female students cover books, transport, and hostel expenses.",
            newlyAdded = true
        ),
        Scholarship(
            id = "new_green_energy_2027",
            title = "State Future Engineers & Clean Energy Grant",
            provider = "State Technical Education Board",
            state = "All States",
            categoryTags = listOf("General", "OBC", "SC", "ST", "EWS", "Minority"),
            educationLevels = listOf("Diploma / Polytechnic", "Undergraduate", "Postgraduate"),
            maxIncome = 500000L,
            minPercentage = 65.0,
            awardAmount = "₹25,000 / year",
            deadline = "20 May 2027",
            applyUrl = "https://scholarships.gov.in",
            applyWhere = "National Scholarship Portal & State Nodal Cell",
            applySteps = listOf(
                "Register OTR on scholarships.gov.in.",
                "Auto-fill your application draft inside Vidya Sahayak AI using Voice AI.",
                "Submit college bonafide, fee receipt, and latest marks memo."
            ),
            requiredDocuments = listOf(
                "Income Certificate (under ₹5L)",
                "Latest Marksheet (65%+)",
                "Tuition Fee Receipt",
                "College Bonafide Certificate",
                "Bank Passbook (Aadhaar-seeded)"
            ),
            summary = "Freshly opened grant for students enrolled in electrical, mechanical, civil, solar, or environmental engineering.",
            isNational = true,
            newlyAdded = true
        )
    )
}
