# data-private — JANGAN COMMIT ISI FOLDER INI

Folder lokal opsional (isinya di-.gitignore-kan):
build.rs memakai berkas di sini sebagai sumber
payload alternatif untuk build lokal, berurutan:
env `SDE_DATA_*` > folder ini > `rust/data/`.

Payload benign (ec2_items, simcity_layout,
help_texts, credit_text) memang hanya punya bentuk
asli di `rust/data/`. Payload sensitif (sc_tables,
pubg_pak_data, pubg_lua_data) TIDAK lagi dibaca
build sebagai payload: sejak model runtime push108
mereka hidup di dalam berkas brain terenkripsi
(`rust/brain/byhozinking.brain`) dan dibuka vault
saat aplikasi dipakai. Salinan di folder ini hanya
berguna untuk pengujian lokal.

Material kunci TIDAK pernah lewat folder ini dan
TIDAK dibutuhkan build sama sekali (lihat
src/brain.rs di krate).
