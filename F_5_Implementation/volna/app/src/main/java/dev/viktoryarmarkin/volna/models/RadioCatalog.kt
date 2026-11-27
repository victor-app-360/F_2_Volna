package dev.viktoryarmarkin.volna.models

import dev.viktoryarmarkin.volna.R

/** Fixed catalog. A website URL is not an audio stream; availability is external. */
object RadioCatalog {
    val stations = listOf(
        Track("radio:bbc", "https://a.files.bbci.co.uk/ms6/live/3441A116-B12E-4D2F-ACA8-C1984642FA4B/audio/simulcast/hls/nonuk/pc_hd_abr_v2/aks/bbc_world_service.m3u8", "BBC World Service", "UK · International news", true, R.drawable.bbc_world_service, russianDescription = "Великобритания · Международные новости"),
        Track("radio:comedyuk", "https://stream.rcs.revma.com/cp7w38a8hxnwv", "Comedy UK", "UK · British stand-up", true, R.drawable.comedy_uk, russianDescription = "Великобритания · Британский стендап"),
        Track("radio:181", "https://listen.181fm.com/181-comedy_128k.mp3", "181.FM Comedy Club", "USA · Talk comedy", true, R.drawable.comedy181, russianDescription = "США · Разговорный юмор"),
        Track("radio:capital", "https://media-ssl.musicradio.com/CapitalUK", "Capital", "UK · Current pop hits", true, R.drawable.capital, russianDescription = "Великобритания · Поп-хиты"),
        Track("radio:heart", "https://media-ssl.musicradio.com/HeartUK", "Heart", "UK · Popular hits", true, R.drawable.heart, russianDescription = "Великобритания · Популярные хиты"),
        Track("radio:lbc", "https://media-ssl.musicradio.com/LBCUK", "LBC", "UK · News and talk", true, R.drawable.lbc, russianDescription = "Великобритания · Новости и обсуждения"),
        Track("radio:wbur", "https://fm909.wbur.org/wbur_www", "WBUR", "USA · News and NPR programs", true, R.drawable.wbur, russianDescription = "США · Новости и программы NPR"),
        Track("radio:marusya", "https://cdn.radio-holding.ru/marusya_default", "Marusya FM", "Russia · Russian hits", true, R.drawable.marusya, "Маруся FM", "Россия · Русские хиты"),
        Track("radio:europa", "https://ep256.hostingradio.ru:8052/europaplus256.mp3", "Europa Plus", "Russia · Pop music", true, R.drawable.europa_plus, "Европа Плюс", "Россия · Поп-музыка"),
        Track("radio:retro", "https://retro.hostingradio.ru:8043/retro256.mp3", "Retro FM", "Russia · Classic hits", true, R.drawable.retro_fm, "Ретро FM", "Россия · Хиты прошлых лет"),
        Track("radio:shanson", "https://chanson.hostingradio.ru:8041/chanson256.mp3", "Radio Shanson", "Russia · Russian chanson", true, R.drawable.shanson, "Радио Шансон", "Россия · Русский шансон"),
        Track("radio:humor", "https://pub0201.101.ru:8443/stream/air/aac/64/102", "Humor FM", "Russia · Comedy and music", true, R.drawable.humor_fm, "Юмор FM", "Россия · Юмор и музыка")
    )
}

