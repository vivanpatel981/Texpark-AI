package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val SpaceGroteskFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val PlusJakartaSansFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val JetBrainsMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
val PlayfairDisplayFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
val OutfitFamily = FontFamily(Font(R.font.outfit, FontWeight.Normal))
val PacificoFamily = FontFamily(Font(R.font.pacifico, FontWeight.Normal))
val LoraFamily = FontFamily(Font(R.font.lora, FontWeight.Normal))
val BebasNeueFamily = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))
val DmSansFamily = FontFamily(Font(R.font.dm_sans, FontWeight.Normal))
val CinzelFamily = FontFamily(Font(R.font.cinzel, FontWeight.Normal))
val SyneFamily = FontFamily(Font(R.font.syne, FontWeight.Normal))
val PoppinsFamily = FontFamily(Font(R.font.poppins, FontWeight.Normal))
val CormorantGaramondFamily = FontFamily(Font(R.font.cormorant_garamond, FontWeight.Normal))
val FiraCodeFamily = FontFamily(Font(R.font.fira_code, FontWeight.Normal))
val DancingScriptFamily = FontFamily(Font(R.font.dancing_script, FontWeight.Normal))
val OswaldFamily = FontFamily(Font(R.font.oswald, FontWeight.Normal))
val MontserratFamily = FontFamily(Font(R.font.montserrat, FontWeight.Normal))
val CaveatFamily = FontFamily(Font(R.font.caveat, FontWeight.Normal))
val InterFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val RobotoFamily = FontFamily(Font(R.font.roboto, FontWeight.Normal))
val OpenSansFamily = FontFamily(Font(R.font.open_sans, FontWeight.Normal))
val LatoFamily = FontFamily(Font(R.font.lato, FontWeight.Normal))
val RalewayFamily = FontFamily(Font(R.font.raleway, FontWeight.Normal))
val NunitoFamily = FontFamily(Font(R.font.nunito, FontWeight.Normal))
val MerriweatherFamily = FontFamily(Font(R.font.merriweather, FontWeight.Normal))
val AbrilFatfaceFamily = FontFamily(Font(R.font.abril_fatface, FontWeight.Normal))
val LobsterFamily = FontFamily(Font(R.font.lobster, FontWeight.Normal))
val PermanentMarkerFamily = FontFamily(Font(R.font.permanent_marker, FontWeight.Normal))
val RighteousFamily = FontFamily(Font(R.font.righteous, FontWeight.Normal))
val ComfortaaFamily = FontFamily(Font(R.font.comfortaa, FontWeight.Normal))
val QuicksandFamily = FontFamily(Font(R.font.quicksand, FontWeight.Normal))
val AntonFamily = FontFamily(Font(R.font.anton, FontWeight.Normal))
val BitterFamily = FontFamily(Font(R.font.bitter, FontWeight.Normal))
val SourceCodeProFamily = FontFamily(Font(R.font.source_code_pro, FontWeight.Normal))

data class StudioFontOption(
    val key: String,
    val displayName: String,
    val category: String,
    val family: FontFamily
)

val StudioFonts = listOf(
    StudioFontOption("space_grotesk", "Space Grotesk", "Display Sans", SpaceGroteskFamily),
    StudioFontOption("plus_jakarta_sans", "Plus Jakarta Sans", "Studio Sans", PlusJakartaSansFamily),
    StudioFontOption("inter", "Inter", "Clean UI Sans", InterFamily),
    StudioFontOption("roboto", "Roboto", "Modern Sans", RobotoFamily),
    StudioFontOption("open_sans", "Open Sans", "Humanist Sans", OpenSansFamily),
    StudioFontOption("lato", "Lato", "Warm Sans", LatoFamily),
    StudioFontOption("raleway", "Raleway", "Elegant Sans", RalewayFamily),
    StudioFontOption("nunito", "Nunito", "Rounded Sans", NunitoFamily),
    StudioFontOption("quicksand", "Quicksand", "Soft Sans", QuicksandFamily),
    StudioFontOption("comfortaa", "Comfortaa", "Rounded Display", ComfortaaFamily),
    StudioFontOption("syne", "Syne", "Avant-Garde Display", SyneFamily),
    StudioFontOption("poppins", "Poppins", "Geometric Sans", PoppinsFamily),
    StudioFontOption("montserrat", "Montserrat", "Brand Sans", MontserratFamily),
    StudioFontOption("outfit", "Outfit", "Modern Geometric", OutfitFamily),
    StudioFontOption("dm_sans", "DM Sans", "Clean Minimal", DmSansFamily),
    StudioFontOption("playfair_display", "Playfair Display", "Editorial Serif", PlayfairDisplayFamily),
    StudioFontOption("cormorant_garamond", "Cormorant Garamond", "Luxury Serif", CormorantGaramondFamily),
    StudioFontOption("lora", "Lora", "Classic Serif", LoraFamily),
    StudioFontOption("merriweather", "Merriweather", "Readable Serif", MerriweatherFamily),
    StudioFontOption("bitter", "Bitter", "Slab Serif", BitterFamily),
    StudioFontOption("cinzel", "Cinzel", "Sculpted Serif", CinzelFamily),
    StudioFontOption("abril_fatface", "Abril Fatface", "Display Serif", AbrilFatfaceFamily),
    StudioFontOption("bebas_neue", "Bebas Neue", "Condensed Display", BebasNeueFamily),
    StudioFontOption("oswald", "Oswald", "Headline Display", OswaldFamily),
    StudioFontOption("anton", "Anton", "Impact Display", AntonFamily),
    StudioFontOption("righteous", "Righteous", "Retro Display", RighteousFamily),
    StudioFontOption("jetbrains_mono", "JetBrains Mono", "Developer Mono", JetBrainsMonoFamily),
    StudioFontOption("fira_code", "Fira Code", "Ligature Mono", FiraCodeFamily),
    StudioFontOption("source_code_pro", "Source Code Pro", "Technical Mono", SourceCodeProFamily),
    StudioFontOption("pacifico", "Pacifico", "Signature Script", PacificoFamily),
    StudioFontOption("dancing_script", "Dancing Script", "Calligraphy Script", DancingScriptFamily),
    StudioFontOption("caveat", "Caveat", "Handwritten Script", CaveatFamily),
    StudioFontOption("lobster", "Lobster", "Bold Script", LobsterFamily),
    StudioFontOption("permanent_marker", "Permanent Marker", "Brush Script", PermanentMarkerFamily)
)

fun fontByKey(key: String): StudioFontOption =
    StudioFonts.firstOrNull { it.key == key } ?: StudioFonts.first()

data class CuratedFontPairing(
    val id: String,
    val name: String,
    val headingKey: String,
    val bodyKey: String,
    val vibe: String
)

val CuratedPairings = listOf(
    CuratedFontPairing("p1", "Tech Editorial", "space_grotesk", "plus_jakarta_sans", "Crisp AI SaaS & product launches"),
    CuratedFontPairing("p2", "Luxury Magazine", "playfair_display", "dm_sans", "High-contrast fashion & thought leadership"),
    CuratedFontPairing("p3", "Poster Impact", "bebas_neue", "outfit", "YouTube thumbnails & bold headlines"),
    CuratedFontPairing("p4", "Code Journal", "jetbrains_mono", "inter", "Dev logs, changelogs & technical threads"),
    CuratedFontPairing("p5", "Creator Signature", "pacifico", "dm_sans", "Warm lifestyle stories & quotes"),
    CuratedFontPairing("p6", "Timeless Essay", "cinzel", "lora", "Bookish newsletters & longform essays"),
    CuratedFontPairing("p7", "Avant-Garde Studio", "syne", "poppins", "Futuristic branding & creative agencies"),
    CuratedFontPairing("p8", "Haute Couture", "cormorant_garamond", "montserrat", "Refined beauty, art & editorial cards"),
    CuratedFontPairing("p9", "Terminal Spec", "fira_code", "roboto", "Release notes & API showcase graphics"),
    CuratedFontPairing("p10", "Calligraphy Note", "dancing_script", "lora", "Invitations, poetry & quote reels"),
    CuratedFontPairing("p11", "Sharp Headline", "oswald", "open_sans", "Breaking creator news & vertical shorts"),
    CuratedFontPairing("p12", "Editorial Vogue", "abril_fatface", "lato", "Bold magazine covers & feature stories"),
    CuratedFontPairing("p13", "Longform Reader", "merriweather", "inter", "Clean essays, blogs & newsletters"),
    CuratedFontPairing("p14", "Bold Impact", "anton", "quicksand", "Punchy promo banners & reels covers"),
    CuratedFontPairing("p15", "Retro Synth", "righteous", "nunito", "Playful tech brands & podcast covers"),
    CuratedFontPairing("p16", "Street Marker", "permanent_marker", "poppins", "High-energy creator drops & stickers")
)

val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)
