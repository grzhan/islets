package dev.goldpulse

import org.json.JSONObject
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private val teamNames=mapOf(
    "AFC Bournemouth" to "Bournemouth",
    "Arsenal FC" to "Arsenal",
    "Aston Villa FC" to "Aston Villa",
    "Brentford FC" to "Brentford",
    "Brighton & Hove Albion FC" to "Brighton",
    "Chelsea FC" to "Chelsea",
    "Coventry City FC" to "Coventry",
    "Crystal Palace FC" to "Crystal Palace",
    "Everton FC" to "Everton",
    "Fulham FC" to "Fulham",
    "Hull City AFC" to "Hull",
    "Ipswich Town FC" to "Ipswich",
    "Leeds United FC" to "Leeds",
    "Liverpool FC" to "Liverpool",
    "Manchester City FC" to "Man City",
    "Manchester United FC" to "Man United",
    "Newcastle United FC" to "Newcastle",
    "Nottingham Forest FC" to "Nott'm Forest",
    "Sunderland AFC" to "Sunderland",
    "Tottenham Hotspur FC" to "Tottenham",
    "1. FC Köln" to "FC Koln",
    "1. FC Union Berlin" to "Union Berlin",
    "1. FSV Mainz 05" to "Mainz",
    "Bayer 04 Leverkusen" to "Leverkusen",
    "Borussia Dortmund" to "Dortmund",
    "Borussia Mönchengladbach" to "M'gladbach",
    "Eintracht Frankfurt" to "Ein Frankfurt",
    "FC Augsburg" to "Augsburg",
    "FC Bayern München" to "Bayern Munich",
    "FC Schalke 04" to "Schalke 04",
    "Hamburger SV" to "Hamburg",
    "RB Leipzig" to "RB Leipzig",
    "SC Freiburg" to "Freiburg",
    "SC Paderborn 07" to "Paderborn",
    "SV 07 Elversberg" to "Elversberg",
    "SV Werder Bremen" to "Werder Bremen",
    "TSG 1899 Hoffenheim" to "Hoffenheim",
    "VfB Stuttgart" to "Stuttgart",
    "Athletic Club" to "Ath Bilbao",
    "CA Osasuna" to "Osasuna",
    "Club Atlético de Madrid" to "Ath Madrid",
    "Deportivo Alavés" to "Alaves",
    "Elche CF" to "Elche",
    "FC Barcelona" to "Barcelona",
    "Getafe CF" to "Getafe",
    "Levante UD" to "Levante",
    "Málaga CF" to "Malaga",
    "RC Celta de Vigo" to "Celta",
    "RC Deportivo La Coruña" to "La Coruna",
    "RCD Espanyol de Barcelona" to "Espanol",
    "Rayo Vallecano de Madrid" to "Vallecano",
    "Real Betis Balompié" to "Betis",
    "Real Madrid CF" to "Real Madrid",
    "Real Racing Club de Santander" to "Santander",
    "Real Sociedad de Fútbol" to "Sociedad",
    "Sevilla FC" to "Sevilla",
    "Valencia CF" to "Valencia",
    "Villarreal CF" to "Villarreal",
    "AC Milan" to "Milan",
    "AC Monza" to "Monza",
    "ACF Fiorentina" to "Fiorentina",
    "AS Roma" to "Roma",
    "Atalanta BC" to "Atalanta",
    "Bologna FC 1909" to "Bologna",
    "Cagliari Calcio" to "Cagliari",
    "Como 1907" to "Como",
    "FC Internazionale Milano" to "Inter",
    "Frosinone Calcio" to "Frosinone",
    "Genoa CFC" to "Genoa",
    "Juventus FC" to "Juventus",
    "Parma Calcio 1913" to "Parma",
    "SS Lazio" to "Lazio",
    "SSC Napoli" to "Napoli",
    "Torino FC" to "Torino",
    "US Lecce" to "Lecce",
    "US Sassuolo Calcio" to "Sassuolo",
    "Udinese Calcio" to "Udinese",
    "Venezia FC" to "Venezia",
    "AJ Auxerre" to "Auxerre",
    "AS Monaco FC" to "Monaco",
    "Angers SCO" to "Angers",
    "ES Troyes AC" to "Troyes",
    "FC Lorient" to "Lorient",
    "Le Havre AC" to "Le Havre",
    "Le Mans FC" to "Le Mans",
    "Lille OSC" to "Lille",
    "OGC Nice" to "Nice",
    "Olympique Lyonnais" to "Lyon",
    "Olympique de Marseille" to "Marseille",
    "Paris FC" to "Paris FC",
    "Paris Saint-Germain FC" to "Paris SG",
    "RC Strasbourg Alsace" to "Strasbourg",
    "Racing Club de Lens" to "Lens",
    "Stade Brestois 29" to "Brest",
    "Stade Rennais FC 1901" to "Rennes",
    "Toulouse FC" to "Toulouse"
)

private val resultFiles=listOf("E0","D1","SP1","I1","F1")
internal fun scoresFromCsv(league:Int,season:Int,rows:List<JSONObject>):JSONObject {
    val code=season.toString().takeLast(2)+(season+1).toString().takeLast(2)
    val csv=runCatching{remoteText("https://www.football-data.co.uk/mmz4281/$code/${resultFiles[league]}.csv")}.getOrNull()
    return if(csv==null)feedRows(rows) else addResults(rows,csv)
}
internal fun addResults(rows:List<JSONObject>,csv:String):JSONObject {
    val df=DateTimeFormatter.ofPattern("dd/MM/uuuu")
    val results=csv.lineSequence().drop(1).mapNotNull {s->
        val cols=s.split(',',limit=8)
        if(cols.size<7)return@mapNotNull null
        val date=runCatching{LocalDate.parse(cols[1],df)}.getOrNull()?:return@mapNotNull null
        val h=cols[5].toIntOrNull()?:return@mapNotNull null
        val a=cols[6].toIntOrNull()?:return@mapNotNull null
        (cols[3] to cols[4]) to (date to "$h : $a")
    }.toMap()
    var matched=0
    val all=rows.map {r->
        val a=teamNames[r.optString("a")]?:return@map r
        val b=teamNames[r.optString("b")]?:return@map r
        val (actual,score)=results[a to b]?:return@map r
        val scheduled=dateOf(r.optString("date"))?:return@map r
        if(abs(actual.toEpochDay()-scheduled.toEpochDay())>4)return@map r
        matched++
        if(actual==scheduled)r.changed("score" to score)
        else r.changed("score" to score,"exact" to false,"date" to actual.toString(),"ms" to actual.atTime(12,0).atZone(ZoneOffset.UTC).toInstant().toEpochMilli())
    }
    return feedRows(all.sortedBy{it.optLong("ms")},"matched" to matched)
}
