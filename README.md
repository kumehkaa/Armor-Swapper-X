# Armor Swapper X

Source mod Armor Swapper X yang dipulihkan dari `armorswapperx-1.0.0.jar`,
sekarang versi 1.0.1.
Target: Minecraft Java Edition 1.20.1 dan Minecraft Forge 47.4.29.

## Bangun dan jalankan

Pasang JDK 17, lalu dari PowerShell di folder proyek jalankan:

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
```

JAR hasil build tersedia di `build\libs\`.

## Source dan resource

- Kelas utama, item, dan jaringan: `src/main/java/com/armorswapperx/`
- Menu dan penyimpanan loadout: `src/main/java/com/armorswapperx/screen/`
- Antarmuka klien: `src/main/java/com/armorswapperx/client/`
- Terjemahan, tekstur, model, recipe, dan metadata: `src/main/resources/`

Source Java didecompile dengan CFR lalu nama simbol Minecraft dipetakan ke nama
resmi 1.20.1. Nama variabel lokal dan komentar asli tidak selalu bisa dipulihkan
dari bytecode; tinjau hasilnya sebelum menerbitkan build baru.

Jika ada beberapa item Armor Loadout, wheel dan quick-unequip memilih item di
tangan utama terlebih dahulu, lalu tangan kedua, lalu item pertama di inventory.
Item yang dibuka di menu harus tetap berada di inventory sampai menu ditutup.
Saat memilih wheel, arahkan kursor ke loadout untuk melihat armor tersebut pada
preview model karakter sebelum memilihnya.
Wheel menyediakan layout Simple dan Detailed. Layout Detailed menampilkan armor
tiap slot, total pertahanan/ketangguhan, durability, enchantment, dan loadout aktif.
Statistik juga membandingkan pertahanan dan ketangguhan loadout dengan armor yang
sedang dipakai. Item armor dapat diarahkan untuk melihat tooltip enchantment;
durability 20% atau lebih rendah akan diberi peringatan. Nama loadout dapat diubah
melalui tombol Rename di wheel yang membuka pilihan loadout; nama tampil pada
kedua layout dan tooltip item. Loadout kosong tidak dapat diaktifkan sampai
armor dimasukkan. Daftar statistik dapat digulir. Pilihan yang akan melepas
armor terkutuk Binding atau gagal karena inventory penuh akan ditandai dan
diblokir sebelum ditukar.
