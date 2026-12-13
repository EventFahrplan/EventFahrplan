package nerd.tuxmobil.fahrplan.congress.utils

/**
 * A sealed class to encapsulate all fonts used in this project.
 */
sealed class Font(val fileName: String) {

    sealed class Hack(fileName: String) : Font(fileName) {
        data object Regular : Hack("Hack-Regular.ttf")
    }

    sealed class Jersey(fileName: String) : Font(fileName) {
        data object Normal : Jersey("jersey-10-latin-400-normal.ttf")
    }

    sealed class Roboto(fileName: String) : Font(fileName) {
        data object Regular : Roboto("Roboto-Regular.ttf")
        data object Light : Roboto("Roboto-Light.ttf")
    }

}
