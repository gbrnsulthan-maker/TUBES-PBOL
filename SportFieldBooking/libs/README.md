# Dependency runtime

- `flatlaf-3.4.jar`: dependency UI yang sudah tersedia pada baseline.
- `sqlite-jdbc-3.53.1.0.jar`: driver [Xerial SQLite JDBC](https://github.com/xerial/sqlite-jdbc), diunduh dari [Maven Central](https://repo.maven.apache.org/maven2/org/xerial/sqlite-jdbc/3.53.1.0/). Native library dibundel di JAR; tidak perlu server SQLite atau SLF4J tambahan untuk konfigurasi ini.

SHA-256 SQLite JAR (diverifikasi terhadap checksum Maven Central):
`28aceecfcc9535645bd19fa988385703c7b89982c1506a6855f5942b4032eca6`

Lisensi dependency terdapat di dalam JAR masing-masing. Formatter pengembangan tidak menjadi dependency aplikasi atau bagian paket pengumpulan.
