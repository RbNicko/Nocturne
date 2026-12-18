package com.nocturne.player.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Pixel-art icon set used by the 8-bit skin. Any Material icon not listed
 * here falls back to the original vector.
 */
private const val PIXEL_ICON_PREFIX = "pixel."

fun skinIcon(icon: ImageVector): ImageVector {
    if (!isPixelSkin) return icon
    if (icon.name.startsWith(PIXEL_ICON_PREFIX)) return icon
    return PixelIcons.byName[icon.name.substringAfterLast('.')] ?: icon
}

object PixelIcons {

    private const val GRID = 12

    private fun icon(name: String, vararg rows: String): ImageVector {
        val trimmed = rows.toList()
            .dropWhile { it.isBlank() }
            .dropLastWhile { it.isBlank() }
            .map { it.take(GRID) }
        val minX = trimmed.minOfOrNull { row ->
            row.indexOfFirst { it == '#' }.let { if (it < 0) GRID else it }
        } ?: 0
        val maxX = trimmed.maxOfOrNull { row -> row.indexOfLast { it == '#' } } ?: -1
        val contentWidth = (maxX - minX + 1).coerceAtLeast(1)
        val contentHeight = trimmed.size.coerceAtLeast(1)
        val offsetX = (GRID - contentWidth) / 2f
        val offsetY = (GRID - contentHeight) / 2f
        val path = StringBuilder()
        trimmed.forEachIndexed { rowIndex, row ->
            val y = rowIndex + offsetY
            var x = 0
            while (x < row.length) {
                if (row[x] == '#') {
                    val start = x
                    while (x < row.length && row[x] == '#') x++
                    val left = start - minX + offsetX
                    path.append("M").append(left).append(" ").append(y)
                        .append("h").append(x - start).append("v1h-")
                        .append(x - start).append("Z")
                } else {
                    x++
                }
            }
        }
        return ImageVector.Builder(
            name = PIXEL_ICON_PREFIX + name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = GRID.toFloat(),
            viewportHeight = GRID.toFloat()
        ).addPath(
            pathData = PathParser().parsePathString(path.toString()).toNodes(),
            fill = SolidColor(Color.Black)
        ).build()
    }

    private val play = icon(
        "PlayArrow",
        "....#.......",
        "....##......",
        "....###.....",
        "....####....",
        "....#####...",
        "....####....",
        "....###.....",
        "....##......",
        "....#......."
    )

    private val pause = icon(
        "Pause",
        "............",
        "..##....##..",
        "..##....##..",
        "..##....##..",
        "..##....##..",
        "..##....##..",
        "..##....##..",
        "..##....##..",
        "..##....##..",
        "..##....##..",
        "............",
        "............"
    )

    private val next = icon(
        "SkipNext",
        "..#......#..",
        "..##.....#..",
        "..###....#..",
        "..####...#..",
        "..#####..#..",
        "..######.#..",
        "..#####..#..",
        "..####...#..",
        "..###....#..",
        "..##.....#..",
        "..#......#.."
    )

    private val previous = icon(
        "SkipPrevious",
        "..#......#..",
        "..#.....##..",
        "..#....###..",
        "..#...####..",
        "..#..#####..",
        "..#.######..",
        "..#..#####..",
        "..#...####..",
        "..#....###..",
        "..#.....##..",
        "..#......#.."
    )

    private val shuffle = icon(
        "Shuffle",
        ".##.......#.",
        "...#.....##.",
        "....#....#..",
        ".....#..#...",
        "......##....",
        ".....#..#...",
        "....#....#..",
        "...#.....#..",
        ".##.......#."
    )

    private val repeat = icon(
        "Repeat",
        "......#.....",
        "......##....",
        ".##########.",
        "......##....",
        "......#.....",
        ".....#......",
        "....##......",
        ".##########.",
        "....##......",
        ".....#......"
    )

    private val repeatOne = icon(
        "RepeatOne",
        "..#######...",
        ".#.......#..",
        ".#...#...#..",
        ".#..##...#..",
        ".#...#...#..",
        ".#...#...#..",
        ".#..###..#..",
        ".#.......#..",
        "..#######..."
    )

    private val favorite = icon(
        "Favorite",
        "............",
        "..##....##..",
        ".####..####.",
        ".##########.",
        ".##########.",
        ".##########.",
        "..########..",
        "...######...",
        "....####....",
        ".....##.....",
        "............",
        "............"
    )

    private val favoriteBorder = icon(
        "FavoriteBorder",
        "..##....##..",
        ".#..#..#..#.",
        "#...#..#...#",
        "#..........#",
        "#..........#",
        ".#........#.",
        "..#......#..",
        "...#....#...",
        "....#..#....",
        ".....##....."
    )

    private val more = icon(
        "MoreVert",
        "....####....",
        "....####....",
        "....####....",
        "............",
        "....####....",
        "....####....",
        "....####....",
        "............",
        "....####....",
        "....####....",
        "....####...."
    )

    private val down = icon(
        "KeyboardArrowDown",
        ".##......##.",
        "..##....##..",
        "...##..##...",
        "....####....",
        ".....##....."
    )

    private val up = icon(
        "KeyboardArrowUp",
        ".....##.....",
        "....####....",
        "...##..##...",
        "..##....##..",
        ".##......##."
    )

    private val right = icon(
        "KeyboardArrowRight",
        "...#........",
        "....##......",
        ".....##.....",
        "......##....",
        ".......##...",
        "......##....",
        ".....##.....",
        "....##......",
        "...#........"
    )

    private val back = icon(
        "ArrowBack",
        "....#.......",
        "...##.......",
        ".###########",
        "...##.......",
        "....#......."
    )

    private val quote = icon(
        "FormatQuote",
        ".##########.",
        ".#........#.",
        ".#.######.#.",
        ".#........#.",
        ".#.#####..#.",
        ".#........#.",
        ".#.####...#.",
        ".#........#.",
        ".##########.",
        "...##.......",
        "..##........"
    )

    private val fullscreen = icon(
        "Fullscreen",
        "##........##",
        "#..........#",
        "............",
        "............",
        "............",
        "............",
        "............",
        "............",
        "............",
        "#..........#",
        "##........##",
        "............"
    )

    private val graphicEq = icon(
        "GraphicEq",
        "......##....",
        "......##....",
        "......##....",
        "..##..##..##",
        "..##..##..##",
        "..##..##..##",
        "..##..##..##",
        "..##..##..##",
        "..##..##..##"
    )

    private val musicNote = icon(
        "MusicNote",
        "............",
        "....#####...",
        "....#...#...",
        "....#...#...",
        "....#...#...",
        "....#...#...",
        "....#...#...",
        "..###.###...",
        "..###.###...",
        "..###..##...",
        "............",
        "............"
    )

    private val volumeUp = icon(
        "VolumeUp",
        "............",
        "...#........",
        "...##.......",
        "...###...##.",
        "...####...#.",
        "...#####..#.",
        "...#####..#.",
        "...####...#.",
        "...###...##.",
        "...##.......",
        "...#........",
        "............"
    )

    private val smartDisplay = icon(
        "SmartDisplay",
        "############",
        "#..........#",
        "#....##....#",
        "#...####...#",
        "#..######..#",
        "#..######..#",
        "#...####...#",
        "#....##....#",
        "#..........#",
        "############",
        "............",
        "............"
    )

    private val person = icon(
        "Person",
        "............",
        "....####....",
        "...#....#...",
        "...#....#...",
        "....####....",
        "............",
        "..########..",
        ".#........#.",
        ".#........#.",
        ".#........#.",
        "............",
        "............"
    )

    private val album = icon(
        "Album",
        "...######...",
        "..#......#..",
        ".#..####..#.",
        ".#..#..#..#.",
        ".#..#..#..#.",
        ".#..#..#..#.",
        ".#..####..#.",
        "..#......#..",
        "...######..."
    )

    private val info = icon(
        "Info",
        "............",
        ".....##.....",
        ".....##.....",
        "............",
        "...####.....",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        "...######...",
        "............",
        "............"
    )

    private val timer = icon(
        "Timer",
        "....####....",
        "..##....##..",
        ".#........#.",
        ".#....#...#.",
        ".#....#...#.",
        ".#....###.#.",
        ".#........#.",
        "..#......#..",
        "...######..."
    )

    private val cloudOff = icon(
        "CloudOff",
        "...####.....",
        "..#....#....",
        ".#..##..#...",
        ".#.#..#..#..",
        ".#......#...",
        "..#....#....",
        "...####.....",
        "....##......",
        "...##......."
    )

    private val folder = icon(
        "Folder",
        "..####......",
        ".#....#.....",
        ".#.....#....",
        ".##########.",
        ".#........#.",
        ".#........#.",
        ".#........#.",
        ".##########."
    )

    private val palette = icon(
        "Palette",
        "####..####..",
        "####..####..",
        "####..####..",
        "............",
        "####..####..",
        "####..####..",
        "####..####.."
    )

    private val storage = icon(
        "Storage",
        "............",
        ".##########.",
        ".#........#.",
        ".#.######.#.",
        ".#........#.",
        ".#.######.#.",
        ".#........#.",
        ".#.######.#.",
        ".#........#.",
        ".##########.",
        "............",
        "............"
    )

    private val backup = icon(
        "Backup",
        ".....##.....",
        "....####....",
        "...######...",
        ".....##.....",
        ".....##.....",
        ".##########.",
        ".#........#.",
        ".#.#.##.#.#.",
        ".#........#.",
        "..########.."
    )

    private val upload = icon(
        "Upload",
        "............",
        ".....##.....",
        "....####....",
        "...######...",
        "..###..###..",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        "............",
        "............",
        "............"
    )

    private val download = icon(
        "Download",
        "............",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        "..###..###..",
        "...######...",
        "....####....",
        ".....##.....",
        "............",
        "............",
        "............"
    )

    private val home = icon(
        "Home",
        "............",
        ".....##.....",
        "....####....",
        "...##..##...",
        "..##....##..",
        ".##......##.",
        ".#........#.",
        ".#........#.",
        ".#..#..#..#.",
        ".##########.",
        "............",
        "............"
    )

    private val libraryMusic = icon(
        "LibraryMusic",
        "............",
        ".#...#...#..",
        ".#...#...#..",
        ".#...#...#..",
        ".#...#...#..",
        ".#...#...#..",
        ".#...#...#..",
        ".###...###..",
        ".###...###..",
        "............",
        "............",
        "............"
    )

    private val settings = icon(
        "Settings",
        "....#..#....",
        "..########..",
        ".##..##..##.",
        ".#..####..#.",
        "##.##..##.##",
        "##.##..##.##",
        ".#..####..#.",
        ".##..##..##.",
        "..########..",
        "....#..#...."
    )

    private val refresh = icon(
        "Refresh",
        "....####..##",
        "..##....####",
        ".##.......#.",
        ".#........#.",
        "#.........#.",
        "#.........#.",
        "#.........#.",
        ".#.......#..",
        ".#.......#..",
        "..#.....#...",
        "...#####...."
    )

    private val delete = icon(
        "Delete",
        "............",
        "....####....",
        ".##########.",
        ".#........#.",
        ".#.#.##.#.#.",
        ".#.#.##.#.#.",
        ".#.#.##.#.#.",
        ".#.#.##.#.#.",
        ".#........#.",
        "..########..",
        "............",
        "............"
    )

    private val add = icon(
        "Add",
        "............",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        ".##########.",
        ".##########.",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        "............"
    )

    private val close = icon(
        "Close",
        "............",
        ".##......##.",
        "..##....##..",
        "...##..##...",
        "....####....",
        ".....##.....",
        "....####....",
        "...##..##...",
        "..##....##..",
        ".##......##.",
        "............",
        "............"
    )

    private val check = icon(
        "Check",
        "..........##",
        ".........##.",
        "........##..",
        "..##...##...",
        "..###.##....",
        "...####.....",
        "....##......"
    )

    private val darkMode = icon(
        "DarkMode",
        "....####....",
        "...##..##...",
        "..##........",
        "..##........",
        ".##.........",
        ".##.........",
        ".##.........",
        ".##.........",
        "..##........",
        "..##........",
        "...##..##...",
        "....####...."
    )

    private val search = icon(
        "Search",
        "............",
        "....####....",
        "...#....#...",
        "..#..#...#..",
        "..#..#...#..",
        "..#......#..",
        "...#....#...",
        "....####....",
        "........#...",
        "........##..",
        "............",
        "............"
    )

    private val remove = icon(
        "Remove",
        ".##########.",
        ".##########."
    )

    val byName: Map<String, ImageVector> by lazy {
        mapOf(
            "PlayArrow" to play,
            "Pause" to pause,
            "SkipNext" to next,
            "SkipPrevious" to previous,
            "Shuffle" to shuffle,
            "Repeat" to repeat,
            "RepeatOne" to repeatOne,
            "Favorite" to favorite,
            "FavoriteBorder" to favoriteBorder,
            "MoreVert" to more,
            "KeyboardArrowDown" to down,
            "KeyboardArrowUp" to up,
            "KeyboardArrowRight" to right,
            "ArrowBack" to back,
            "FormatQuote" to quote,
            "Fullscreen" to fullscreen,
            "GraphicEq" to graphicEq,
            "MusicNote" to musicNote,
            "VolumeUp" to volumeUp,
            "SmartDisplay" to smartDisplay,
            "Person" to person,
            "Album" to album,
            "Info" to info,
            "Timer" to timer,
            "CloudOff" to cloudOff,
            "Folder" to folder,
            "Palette" to palette,
            "Storage" to storage,
            "Backup" to backup,
            "Upload" to upload,
            "Download" to download,
            "Home" to home,
            "LibraryMusic" to libraryMusic,
            "Settings" to settings,
            "Refresh" to refresh,
            "Delete" to delete,
            "Add" to add,
            "Close" to close,
            "Check" to check,
            "DarkMode" to darkMode,
            "Search" to search,
            "Remove" to remove
        )
    }
}
