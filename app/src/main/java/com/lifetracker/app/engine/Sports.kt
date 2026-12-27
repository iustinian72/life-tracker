package com.lifetracker.app.engine

/** What you can pick as a workout. Your own list starts short; everything here is one tap away. */
val SPORTS: List<Pair<String, List<String>>> = listOf(
    "Gym" to listOf("Gym Push", "Gym Pull", "Gym Legs", "Gym Upper", "Gym Lower", "Gym Full", "Gym Chest", "Gym Back", "Gym Shoulders", "Gym Arms", "Gym Glutes", "Core and abs", "Calisthenics", "Powerlifting", "Weightlifting", "Kettlebells", "CrossFit", "Circuit training", "HIIT", "Home workout"),
    "Cardio" to listOf("Outdoor running", "Treadmill", "Walking", "Nordic walking", "Cycling", "Mountain biking", "Spinning", "Elliptical", "Stair climber", "Jump rope", "Rowing machine", "Aerobics"),
    "Team sports" to listOf("Football", "Futsal", "Basketball", "Volleyball", "Beach volleyball", "Handball", "Rugby", "American football", "Baseball", "Cricket", "Field hockey", "Ice hockey", "Water polo", "Ultimate frisbee", "Oina"),
    "Racket sports" to listOf("Tennis", "Table tennis", "Badminton", "Padel", "Squash", "Pickleball"),
    "Combat sports" to listOf("Boxing", "Kickboxing", "Muay Thai", "MMA", "Wrestling", "Judo", "Karate", "Taekwondo", "Jiu-jitsu", "Fencing", "Self-defence"),
    "Water sports" to listOf("Swimming", "Water aerobics", "Diving", "Scuba diving", "Surfing", "Kitesurfing", "Paddleboarding", "Kayaking", "Rowing", "Sailing"),
    "Winter sports" to listOf("Skiing", "Cross-country skiing", "Snowboarding", "Ice skating", "Sledding", "Snowshoeing"),
    "Outdoors" to listOf("Hiking", "Climbing", "Bouldering", "Trail running", "Orienteering", "Skateboarding", "Roller skating", "Scooter", "Horse riding", "Parkour", "Paragliding", "Fishing", "Gardening"),
    "Body and mind" to listOf("Yoga", "Pilates", "Stretching", "Mobility", "Tai chi", "Physiotherapy", "Dancing", "Zumba", "Ballet", "Gymnastics"),
    "Precision and other" to listOf("Golf", "Bowling", "Darts", "Archery", "Shooting", "Billiards", "Athletics", "Triathlon", "Karting", "Motorsport", "Physical education"),
)
val ALL_SPORTS: List<String> = SPORTS.flatMap { it.second }
