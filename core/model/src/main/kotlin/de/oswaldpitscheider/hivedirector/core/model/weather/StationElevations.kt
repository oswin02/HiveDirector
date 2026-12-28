package de.oswaldpitscheider.hivedirector.core.model.weather

/**
 * The elevation in metres of the stations of the province by their code (GD-30, ADR 0131), from the Open Data Hub
 * ("Weather info in real-time", CC0) as of 2026-12-28. The interface the app fetches from does not have it. A station
 * that is missing here has no known elevation.
 */
object StationElevations {
    private val METRES: Map<String, Int> = mapOf(
        "00390SF" to 2040, // Graun Schöneben
        "00700WS" to 2926, // Graun Elferspitze
        "01080SF" to 2450, // Melag Pratznerberg
        "01110MS" to 1842, // Langtaufers Grub
        "02200MS" to 1499, // St. Valentin a.d. Haide
        "02500MS" to 1310, // Marienberg
        "02700SF" to 2460, // Schleis Kloangruebes
        "03100MS" to 1235, // Taufers i.M.
        "06040WS" to 3328, // Sulden Schöntaufspitze
        "06090SF" to 2825, // Sulden Madritsch
        "06400MS" to 1907, // Sulden
        "07740WS" to 2475, // Trafoi Zaufenkofel
        "08200MS" to 874, // Laas Eyrs
        "09700MS" to 698, // Schlanders
        "11400MS" to 1720, // Hintermartell
        "15000SF" to 3035, // Schnals Teufelsegg
        "15050WS" to 3220, // Schnals Grawand
        "15590SF" to 1950, // Schnals Finail
        "15800MS" to 1700, // Schnals Vernagt
        "19300MS" to 541, // Naturns
        "20050SF" to 2230, // Timmelsalm
        "20500MS" to 1640, // Pfelders
        "20690SF" to 2015, // Pfelders Grünboden
        "20720WS" to 2926, // Pfelders Rauhjoch
        "20910MS" to 1145, // Platt in Passeier
        "22210MS" to 588, // St. Martin in Passeier
        "23200MS" to 330, // Meran
        "24300SF" to 2255, // Ulten Rossbänke
        "24400MS" to 1900, // Ulten Weißbrunn
        "25900MS" to 1142, // St. Walburg
        "27100MS" to 254, // Gargazon
        "31410MS" to 1154, // Pflersch
        "31810SF" to 1960, // Ladurns
        "33500MS" to 1440, // Pfitsch St. Jakob
        "34200WS" to 3399, // Signalgipfel Wilder Freiger
        "34500MS" to 1364, // Ridnaun
        "35100WS" to 2145, // Jaufenkamm
        "35205SF" to 1907, // Ratschings Wasserfaller Alm
        "37100MS" to 943, // Sterzing
        "37700MS" to 850, // Franzensfeste Grasstein
        "39100MS" to 585, // Brixen - Vahrn
        "41000MS" to 1219, // Toblach
        "42700MS" to 1350, // St. Veit in Prags
        "42830SF" to 2340, // Prags Rossalm
        "43200MS" to 1131, // Welsberg
        "44500MS" to 1412, // St. Magdalena in Gsies
        "45100WS" to 2747, // Gsies Regelspitze
        "45200SF" to 2152, // Gsies Pfinnalm
        "47400MS" to 1320, // Antholz Obertal
        "50360SF" to 2006, // Prettau Merbalm
        "50400WS" to 3105, // Prettau Lengspitze
        "50500MS" to 1450, // Prettau
        "53200SF" to 2155, // Weissenbach Fadner Alm
        "54100SF" to 2450, // Rein i.T. Tristenboden
        "54500MS" to 1562, // Rein in Taufers
        "56500MS" to 1141, // Mühlwald
        "56900MS" to 851, // Sand i.T. Mühlen
        "59700MS" to 828, // Bruneck
        "61300MS" to 1530, // Corvara
        "61690SF" to 2050, // Abtei Piz La Ila
        "61720WS" to 2985, // Abtei Piz Pisciadù
        "62270SF" to 2297, // Campill Kreuzkofeljoch
        "62600MS" to 1150, // St. Martin in Thurn
        "65350MS" to 746, // Obervintl
        "65600MS" to 1349, // Terenten
        "66000WS" to 2808, // Pfunders Dannelspitz
        "66100SF" to 2050, // Pfunders Stutzenalm
        "66500MS" to 1168, // Pfunders
        "68600MS" to 1410, // Vals
        "69900MS" to 2472, // Plose
        "71510MS" to 1327, // Villnöss
        "73500MS" to 1594, // Wolkenstein
        "74200MS" to 2055, // Seiser Alm Zallinger
        "74900MS" to 490, // Barbian Kollmann
        "75600MS" to 840, // Völs am Schlern
        "78110MS" to 1715, // Karerpass
        "78305MS" to 1128, // Welschnofen
        "78480SF" to 2125, // Deutschnofen Obereggen
        "79300MS" to 987, // Ritten Siffian
        "80100SF" to 2100, // Pens Tramintal
        "80300MS" to 1453, // Pens
        "82200MS" to 970, // Sarnthein
        "82500WS" to 2260, // Rittner Horn
        "82910MS" to 970, // Jenesien
        "83200MS" to 245, // Bozen
        "85120MS" to 1470, // Deutschnofen
        "85700MS" to 226, // Branzoll
        "86600MS" to 224, // Laimburg
        "86900MS" to 250, // Auer
        "87300MS" to 1551, // Radein
        "88820MS" to 212, // Salurn
        "89190MS" to 495, // Kaltern Oberplanitzing
        "90005SF" to 2142, // Proveis Samerberg
        "90200MS" to 1860, // Gantkofel
        "91180SF" to 1910, // Sexten Rotwandwiesen
        "91210WS" to 2906, // Toblach Hochebenkofel
        "91510MS" to 1322, // Sexten
    )

    fun of(code: String): Int? = METRES[code]
}
