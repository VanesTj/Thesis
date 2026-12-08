
from flask import Flask, request, jsonify

from TRANSFORMER_COMPARISON import (
    search_food_additives,
    database,
    model,
    load_substance_to_cas,
    load_cas_to_metadata
   
)

app = Flask(__name__)

# ==================================================
# LOAD CAS LOOKUP
# Model, database, dan CAS lookup dimuat satu kali.
# Model berasal dari TRANSFORMER_COMPARISON.py.
# ==================================================

print("Loading CAS lookup...")

# cas_lookup_dict = load_cas_lookup('fda_food_substances_clean.csv')
# cas_lookup_dict = load_cas_lookup('combined_SAFI_OpenFoodTox.csv')
cas_flag_lookup_dict = load_substance_to_cas('experiment_processed_SAFI_flagged_v2.csv')
metadata_lookup_dict = load_cas_to_metadata('combined_SAFI_OpenFoodTox.csv')


print("CAS lookup loaded successfully.")
print("Flask API is ready.")


# ==================================================
# API ENDPOINT
# ==================================================

@app.route("/api/getCasList", methods=["POST"])
def get_cas_list():

    # Baca request JSON
    req_data = request.get_json(silent=True)

    # Validasi format request
    if not isinstance(req_data, dict):
        return jsonify({
            "error": "Request harus menggunakan format JSON."
        }), 400

    # Validasi key ingredients
    ingredients_list = req_data.get("ingredients")

    if not isinstance(ingredients_list, list):
        return jsonify({
            "error": "Key 'ingredients' wajib berisi list."
        }), 400

    # Validasi isi list
    if not all(
        isinstance(item, str) and item.strip()
        for item in ingredients_list
    ):
        return jsonify({
            "error": "Semua ingredients harus berupa string nonkosong."
        }), 400

    try:
        # Cari food additives berdasarkan embedding
        cas_results = search_food_additives(
            queries_list=ingredients_list,
            database=database,
            model=model,
            cas_flag_lookup_dict=cas_flag_lookup_dict,
            metadata_lookup_dict=metadata_lookup_dict,
            threshold=0.55
        )

        # Return hasil dalam format JSON
        return jsonify({
            "cas_list": cas_results
        }), 200

    except Exception:
        # Detail error tetap tersedia di terminal Flask
        app.logger.exception(
            "Error saat mencari CAS food additives."
        )

        return jsonify({
            "error": "Terjadi kesalahan saat memproses pencarian CAS."
        }), 500


# ==================================================
# RUN FLASK SERVER
# ==================================================

if __name__ == "__main__":

    app.run(
        host="127.0.0.1",
        port=5000,
        debug=False,
        use_reloader=False
    )
