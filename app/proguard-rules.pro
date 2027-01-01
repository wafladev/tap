# Плитки и активность запускаются системой по имени компонента,
# поэтому при включении minify их нельзя переименовывать.
-keep class dev.wafla.tap.tiles.** { *; }
-keep class dev.wafla.tap.MainActivity { *; }
