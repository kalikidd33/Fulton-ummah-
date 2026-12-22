package com.example.data

object SeedData {

    val communityRoles = listOf(
        "Member",
        "Volunteer",
        "Student",
        "Organizer",
        "Educator"
    )

    val interestOptions = listOf(
        "Jumu'ah Carpool",
        "Youth & Campus",
        "Charity & Relief",
        "Halal Cooking",
        "Qur'an Study",
        "Family Meetups",
        "Sports & Outdoors",
        "New Muslims"
    )

    val forumCategories = listOf(
        "All",
        "General",
        "Q&A",
        "Youth & Campus",
        "Family",
        "Volunteers",
        "Ramadan & Eid"
    )

    val eventCategories = listOf(
        "Jumu'ah",
        "Halaqah",
        "Potluck",
        "Youth",
        "Service",
        "Community"
    )

    val charityCategories = listOf(
        "Food Relief",
        "Masjid Support",
        "Education",
        "Emergency Aid",
        "Seasonal"
    )

    // Real, verified Mid-Missouri mosques, halal restaurants & markets near Fulton, MO
    val curatedDirectoryPlaces: List<DirectoryPlace> = listOf(
        DirectoryPlace(
            id = "curated_iccm",
            creatorId = "curated",
            name = "Islamic Center of Central Missouri (ICCM)",
            placeType = "mosque",
            halalTag = "Full Masjid & Jumu'ah",
            area = "Columbia, MO (~28 min)",
            address = "201 S. 5th St., Columbia, MO 65201",
            phone = "(573) 875-4633",
            website = "https://theiccm.org",
            hours = "Daily 5 prayers • Friday Jumu'ah",
            notes = "Closest major full-service mosque serving Fulton and Central Missouri since 1983. Sisters area, weekend school, and community events."
        ),
        DirectoryPlace(
            id = "curated_jcmc",
            creatorId = "curated",
            name = "Jefferson City Muslim Community (JCMC)",
            placeType = "mosque",
            halalTag = "Full Masjid & Cemetery",
            area = "Jefferson City, MO (~30 min)",
            address = "5124 Moreau Ridge Rd., Jefferson City, MO 65109",
            phone = "(573) 632-4201",
            website = "https://jeffersonmosque.weebly.com/",
            hours = "Daily prayers • Friday Jumu'ah",
            notes = "Welcoming state-capital mosque featuring main prayer hall, community gathering spaces, and attached Muslim cemetery."
        ),
        DirectoryPlace(
            id = "curated_dada_doner",
            creatorId = "curated",
            name = "Dada Doner",
            placeType = "restaurant",
            halalTag = "Halal-Friendly Turkish",
            area = "Columbia, MO (~28 min)",
            address = "1201 E Broadway, Columbia, MO 65201",
            phone = "",
            website = "https://dadadoner.com",
            hours = "Call or check website for hours",
            notes = "Fast-casual Turkish & Mediterranean doner kebabs, gyro platters, falafel, soups, and baklava. Confirm specific meat sourcing with staff."
        ),
        DirectoryPlace(
            id = "curated_med_mex",
            creatorId = "curated",
            name = "Med Mex Cafe",
            placeType = "restaurant",
            halalTag = "Muslim-Owned • Halal",
            area = "Columbia, MO (~26 min)",
            address = "2609 E Broadway, Columbia, MO 65201",
            phone = "",
            website = "https://www.visitcolumbiamo.com",
            hours = "Check hours before visiting",
            notes = "Popular Muslim-owned Mediterranean and Mexican fusion cafe known locally for halal gyros and shawarma bowls."
        ),
        DirectoryPlace(
            id = "curated_syrian_kitchen",
            creatorId = "curated",
            name = "The Syrian Kitchen",
            placeType = "restaurant",
            halalTag = "Middle Eastern",
            area = "Columbia, MO (~28 min)",
            address = "600 Business Loop 70 W, Columbia, MO 65203",
            phone = "",
            website = "https://orderthesyriankitchen.com",
            hours = "Check online ordering for hours",
            notes = "Authentic Syrian staples including beef kebabs, shish tawuk, chicken platters, and fresh taboulah. Verify current halal certification when ordering."
        ),
        DirectoryPlace(
            id = "curated_ay_market",
            creatorId = "curated",
            name = "A+Y Global Market",
            placeType = "market",
            halalTag = "Halal Meat & Groceries",
            area = "Columbia, MO (~28 min)",
            address = "Downtown Columbia, MO 65201",
            phone = "",
            website = "https://ayglobalmarket.store",
            hours = "Check store website for daily hours",
            notes = "Primary international grocery market near Fulton stocking Middle Eastern spices, staples, and halal meat cuts."
        )
    )

    // Public organization / official mosque contact directory (no private user PII)
    val officialLeaderContacts: List<LeaderContact> = listOf(
        LeaderContact(
            id = "lead_iccm_office",
            name = "ICCM Mosque Office",
            title = "Imam & Community Inquiries",
            organization = "Islamic Center of Central Missouri",
            area = "Columbia / Serving Fulton",
            phone = "(573) 875-4633",
            email = "",
            website = "https://theiccm.org",
            availability = "Daily prayer times & Jumu'ah",
            focusAreas = listOf("Religious Guidance", "New Muslims", "Youth", "Janazah")
        ),
        LeaderContact(
            id = "lead_jcmc_office",
            name = "JCMC Board & Prayer Hall",
            title = "Regional Masjid Leadership",
            organization = "Jefferson City Muslim Community",
            area = "Jefferson City / Serving Fulton",
            phone = "(573) 632-4201",
            email = "",
            website = "https://jeffersonmosque.weebly.com/",
            availability = "Call for Jumu'ah & program schedule",
            focusAreas = listOf("Jumu'ah", "Community Support", "Cemetery", "Interfaith")
        ),
        LeaderContact(
            id = "lead_jcmc_alt",
            name = "JCMC Outreach Line",
            title = "Secondary Community Contact",
            organization = "Jefferson City Muslim Community",
            area = "Jefferson City, MO",
            phone = "(573) 889-0626",
            email = "",
            website = "https://jeffersonmosque.weebly.com/",
            availability = "Community & event coordination",
            focusAreas = listOf("Events", "Visitors", "Family Programs")
        )
    )

    val defaultRoomTemplates = listOf(
        RoomTemplate(
            id = "room_fulton_general",
            title = "Fulton General",
            description = "Daily salaams, local updates, and announcements for Fulton & Callaway County.",
            welcomeMessage = "Assalamu Alaikum everyone! Welcome to the Fulton Ummah community chat."
        ),
        RoomTemplate(
            id = "room_jumuah_carpool",
            title = "Jumu'ah Carpool",
            description = "Coordinate Friday rides from Fulton to ICCM (Columbia) or JCMC (Jefferson City).",
            welcomeMessage = "Share open seats or request a ride for Friday Jumu'ah here."
        ),
        RoomTemplate(
            id = "room_campus_youth",
            title = "Westminster & WWU",
            description = "Students and young professionals studying in Fulton.",
            welcomeMessage = "Connect for campus study circles, rides, and halal dinner runs!"
        ),
        RoomTemplate(
            id = "room_brothers_circle",
            title = "Brothers Circle",
            description = "Brotherhood, sports meetups, reminders, and local support.",
            welcomeMessage = "Salaam brothers — feel free to organize pickup games or coffee meetups."
        ),
        RoomTemplate(
            id = "room_sisters_circle",
            title = "Sisters Circle",
            description = "Sisterhood, chai nights, family recommendations, and support.",
            welcomeMessage = "Salaam sisters — welcome! Use this space to connect warmly."
        )
    )

    val defaultForumTemplates = listOf(
        ForumTemplate(
            id = "forum_welcome_fulton",
            category = "General",
            title = "Welcome! Introduce yourself to Fulton Ummah",
            body = "Assalamu Alaikum neighbors! Share a little about yourself, whether you're in Fulton, a student at Westminster or William Woods, or commuting nearby. Let's build a warm, supportive local network."
        ),
        ForumTemplate(
            id = "forum_halal_tips",
            category = "Q&A",
            title = "Best halal grocery & restaurant stops from Fulton?",
            body = "Many of us drive to Columbia for A+Y Global Market, Dada Doner, Med Mex Cafe, and The Syrian Kitchen. Drop your favorite dishes, hours tips, or group grocery runs here!"
        )
    )

    val defaultEventTemplates = listOf(
        EventTemplate(
            id = "evt_jumuah_carpool",
            title = "Friday Jumu'ah Carpool to ICCM",
            category = "Jumu'ah",
            location = "Fulton Meetup (see chat for spot)",
            daysFromNow = 3,
            hour = 12,
            minute = 15,
            description = "Weekly carpool from Fulton to the Islamic Center of Central Missouri in Columbia. RSVP so drivers can coordinate open seats."
        ),
        EventTemplate(
            id = "evt_community_halaqah",
            title = "Evening Chai & Reflection Circle",
            category = "Halaqah",
            location = "Callaway County Area, Fulton, MO",
            daysFromNow = 6,
            hour = 18,
            minute = 30,
            description = "Open community discussion, short Qur'an reflection, and warm tea. Families and college students warmly invited."
        )
    )

    val defaultCharityTemplates = listOf(
        CharityTemplate(
            id = "charity_food_pantry",
            title = "Fulton Winter Family Food Boxes",
            organizer = "Fulton Community Relief Volunteers",
            category = "Food Relief",
            summary = "Monthly boxes of halal staples, fresh produce, rice, lentils, and cooking essentials shared discreetly with families in need across Callaway County.",
            goalCents = 250000L,
            contactPhone = "(573) 875-4633",
            contactEmail = "",
            officialUrl = "https://theiccm.org"
        ),
        CharityTemplate(
            id = "charity_iccm_support",
            title = "Regional Masjid Upkeep & Youth Fund",
            organizer = "Islamic Center of Central Missouri",
            category = "Masjid Support",
            summary = "Support ongoing maintenance, utilities, weekend school supplies, and hospitality programs at Central Missouri's historic mosque serving Fulton residents.",
            goalCents = 500000L,
            contactPhone = "(573) 875-4633",
            contactEmail = "",
            officialUrl = "https://theiccm.org"
        ),
        CharityTemplate(
            id = "charity_student_packs",
            title = "Student Emergency & Ramadan Iftar Fund",
            organizer = "Mid-Missouri Ummah Outreach",
            category = "Seasonal",
            summary = "Sponsor warm community iftars, Eid gifts for children, and emergency assistance for local international students far from home.",
            goalCents = 150000L,
            contactPhone = "(573) 632-4201",
            contactEmail = "",
            officialUrl = "https://jeffersonmosque.weebly.com/"
        )
    )
}
