# %%
import json
import numpy as np
import math
from sentence_transformers import SentenceTransformer
import pandas as pd
import os


# %%
# Muat berkas JSON hasil embedding
with open('food_additive_transformer_embeddings.json', 'r', encoding='utf-8') as f:
    database = json.load(f)

# %%
# 2. Fungsi untuk menghitung cosine similarity
def cosine_similarity(vec_a, vec_b):
    a = np.array(vec_a)
    b = np.array(vec_b)
    return np.dot(a, b) / (np.linalg.norm(a) * np.linalg.norm(b))

# %%
# model transformer
# os.environ['HF_HOME'] = 'C:/Users/Gavi/.cache/huggingface'
model = SentenceTransformer('all-MiniLM-L6-v2')


# %%
def _clean_str(val):
    if val is None or pd.isna(val):
        return ""
    text = str(val).strip()
    if text.upper() in ("", "NAN", "NONE", "N/A"):
        return ""
    return text

def load_substance_to_cas(csv_filepath):
    df = pd.read_csv(csv_filepath)
    substance_to_cas = {}

    for col in ["CAS Reg No (or other ID)", "Substance", "Other Names", "Used for (Technical Effect)","non_pure","flag"]:
        if col in df.columns:
            df[col] = df[col].fillna("N/A").astype(str).str.strip()

    if "Substance" not in df.columns or "CAS Reg No (or other ID)" not in df.columns:
        return substance_to_cas

    for _, row in df.iterrows():
        sub_clean = _clean_str(row.get("Substance", ""))
        if not sub_clean:
            continue

        cas_clean = _clean_str(row.get("CAS Reg No (or other ID)", ""))
        tech_clean = _clean_str(row.get("Used for (Technical Effect)", ""))
        flag_clean = _clean_str(row.get("flag",""))

        key = sub_clean.upper()
        if key not in substance_to_cas:
            substance_to_cas[key] = {
                "cas_number": cas_clean if cas_clean else "N/A",
                "used_for_technical_effect": tech_clean if tech_clean else "N/A",
                "flag":flag_clean if flag_clean else "N/A"
            }

    return substance_to_cas

def load_cas_to_metadata(csv_filepath="combined_SAFI_OpenFoodTox.csv"):
    df = pd.read_csv(csv_filepath)
    cas_to_metadata = {}

    all_cols = [
        "CAS_FINAL",
        "Substance",
        "Other Names",
        "Used for (Technical Effect)",
        "non_pure",
        "NAMA_ZAT",
        "EFSA PARAM CODE",
        "MolecularStructuralInfo.MolecularFormula",
        "FUNGSI_DOMAIN_PANGAN",
        "KATEGORI_REGULASI",
        "EFSA_QUESTION_NUMBER",
        "JUDUL_ARTIKEL_EFSA",
        "DOI_LINK_EFSA",
        "ADI_VALUE",
        "ARFD_VALUE",
        "EFEK_KRITIS_ADI",
        "JUSTIFIKASI_BAHAYA_ADI",
        "POPULASI_TARGET",
        "DISKUSI_TOKSIKOLOGI",
        "NOAEL_LOAEL_KEHAMILAN_JANIN",
        "RINGKASAN_STUDI_KEHAMILAN_JANIN",
        "SEMUA_NOAEL_LOAEL_STUDI",
        "DAFTAR_STUDI_DAN_REFERENSI",
    ]

    for col in all_cols:
        if col in df.columns:
            df[col] = df[col].fillna("N/A").astype(str).str.strip()

    if "CAS_FINAL" not in df.columns:
        return cas_to_metadata

    for _, row in df.iterrows():
        cas_key = _clean_str(row.get("CAS_FINAL", "")).upper()
        if not cas_key or cas_key in cas_to_metadata:
            continue

        cas_to_metadata[cas_key] = {
            "substance": row.get("Substance", "N/A"),
            "other_names": row.get("Other Names", "N/A"),
        
            "fungsi_domain_pangan": row.get("FUNGSI_DOMAIN_PANGAN", "N/A"),
          
            "judul_artikel_efsa": row.get("JUDUL_ARTIKEL_EFSA", "N/A"),
           
            "adi_value": row.get("ADI_VALUE", "N/A"),
            "arfd_value": row.get("ARFD_VALUE", "N/A"),
            "efek_kritis_adi": row.get("EFEK_KRITIS_ADI", "N/A"),
            "justifikasi_bahaya_adi": row.get("JUSTIFIKASI_BAHAYA_ADI", "N/A"),
            "populasi_target": row.get("POPULASI_TARGET", "N/A"),
            # "diskusi_toksikologi": row.get("DISKUSI_TOKSIKOLOGI", "N/A"),
            "noael_loael_kehamilan_janin": row.get("NOAEL_LOAEL_KEHAMILAN_JANIN", "N/A"),
            "ringkasan_studi_kehamilan_janin": row.get("RINGKASAN_STUDI_KEHAMILAN_JANIN", "N/A"),
            "semua_noael_loael_studi": row.get("SEMUA_NOAEL_LOAEL_STUDI", "N/A"),
            "daftar_studi_dan_referensi": row.get("DAFTAR_STUDI_DAN_REFERENSI", "N/A"),
        }

    return cas_to_metadata

cas_flag_lookup_dict = load_substance_to_cas('experiment_processed_SAFI_flagged_v2.csv')
metadata_lookup_dict = load_cas_to_metadata('combined_SAFI_OpenFoodTox.csv')

article_df = pd.read_excel('SubstanceFlag_Articles.xlsx')
tech_effect_df = pd.read_excel('TechEffectExplanation.xlsx')

def _is_empty_flag(val: str) -> bool:
    cleaned = _clean_str(val)
    return cleaned == "" or cleaned.upper() in {"N/A", "NA", "NONE", "NULL"}

def search_food_additives(queries_list, database, model, cas_flag_lookup_dict, metadata_lookup_dict=None, threshold=0.55):
    cas_results = []
  
    if cas_flag_lookup_dict is None:
        cas_flag_lookup_dict = {}
    if metadata_lookup_dict is None:
        metadata_lookup_dict = {}


    prohibited = (
        "Prohibited\n"
        "A substance marked as Prohibited means that the FDA does not allow it to be used "
        "for the specified food purpose under applicable regulations. This may be due to "
        "safety concerns or regulatory restrictions. For pregnant women, this means the "
        "substance should not be assumed safe for consumption."
    )

    delisted = (
        "Delisted\n"
        "A substance marked as Delisted means that it has been removed from a particular "
        "FDA regulatory list or its previous authorization is no longer active for the "
        "relevant use."
    )

    for query_text in queries_list:
        query_vector = model.encode(query_text)
        matched_candidates = []
        highest_score = threshold
        best_substance = None
        scores_debug = []

        for item in database["data"]:
            score = float(cosine_similarity(query_vector, item["embedding"]))
            sub_name = item.get("substance")
            scores_debug.append((score, sub_name))

            if score > threshold:
                matched_candidates.append({
                    "substance": sub_name,
                    "score": score,
                })

            if score > highest_score:
                highest_score = score
                best_substance = sub_name

        matched_candidates.sort(key=lambda x: x["score"], reverse=True)
        top_3 = sorted(scores_debug, key=lambda x: x[0], reverse=True)[:3]
        print(
            f"Query: {query_text} | Top-1: {best_substance} ({highest_score:.4f}) "
            f"| Above threshold ({len(matched_candidates)}): {matched_candidates} | Top-3: {top_3}"
        )

        if not matched_candidates:
            # cas_results.append(_empty_result(query_text, score=0.0, matched=False))
            continue

        candidate = matched_candidates[0]
        substance_name = candidate["substance"]
        cand_score = candidate["score"]

        sub_key = _clean_str(substance_name).upper()
        sub_info = cas_flag_lookup_dict.get(sub_key, {})

        cas_number = _clean_str(sub_info.get("cas_number", "N/A")) or "N/A"
        tech_effect_raw = (
            _clean_str(sub_info.get("used_for_technical_effect", "N/A")) or "N/A"
        )

        tech_effects = [
            _clean_str(te_item)
            for te_item in tech_effect_raw.split("|")
            if _clean_str(te_item) and _clean_str(te_item).upper() != "N/A"
        ]

        flag_info = sub_info.get("flag", "N/A")

        article_value = []
        explanation_value = []

        if not _is_empty_flag(flag_info):
            matched_articles = article_df[
                article_df["Substance"].astype(str).str.strip().str.upper()
                == flag_info.upper()
            ]
            if not matched_articles.empty:
                art_text = _clean_str(matched_articles.iloc[0].get("Articles", ""))
                if art_text:
                    article_value = [art_text]
        else:
            matched_exps = []
            for te in tech_effects:
                row_match = tech_effect_df[
                    tech_effect_df["Kategori (technical effect)"]
                    .astype(str)
                    .str.strip()
                    .str.upper()
                    == te.upper()
                ]
                for _, r in row_match.iterrows():
                    exp_val = _clean_str(r.get("ExplanationAndPregnancyRelated", ""))
                    if exp_val and exp_val not in matched_exps:
                        matched_exps.append(exp_val)

            explanation_value = matched_exps

        base_effect = (
            article_value
            if not _is_empty_flag(flag_info)
            else explanation_value
        )

        if isinstance(base_effect, list):
            combined_effect = list(base_effect)
        elif base_effect:
            combined_effect = [str(base_effect)]
        else:
            combined_effect = []

        sub_upper = sub_key.upper()
        if "--PROHIBITED" in sub_upper and prohibited not in combined_effect:
            combined_effect.append(prohibited)
        if "--DELISTED" in sub_upper and delisted not in combined_effect:
            combined_effect.append(delisted)

        cas_key = cas_number.upper() if cas_number != "N/A" else ""
        meta = metadata_lookup_dict.get(cas_key, {}) if cas_key else {}

        cas_results.append({
            "query": query_text,
            "matched": True,
            "similarity_score": round(cand_score, 4),
            "substance": sub_key,
            "CAS": {
                "cas_number": cas_number,
            },
            "TechnicalEffect": {
                "used_for_technical_effect": combined_effect
            },
            "metadata": {
                "other_names": meta.get("other_names", "N/A"),
                "fungsi_domain_pangan": meta.get("fungsi_domain_pangan", "N/A"),
                "judul_artikel_efsa": meta.get("judul_artikel_efsa", "N/A"),
                "adi_value": meta.get("adi_value", "N/A"),
                "arfd_value": meta.get("arfd_value", "N/A"),
                "efek_kritis_adi": meta.get("efek_kritis_adi", "N/A"),
                "justifikasi_bahaya_adi": meta.get(
                    "justifikasi_bahaya_adi", "N/A"
                ),
                "diskusi_toksikologi": meta.get("diskusi_toksikologi", "N/A"),
                "noael_loael_kehamilan_janin": meta.get(
                    "noael_loael_kehamilan_janin", "N/A"
                ),
                "ringkasan_studi_kehamilan_janin": meta.get(
                    "ringkasan_studi_kehamilan_janin", "N/A"
                ),
                "semua_noael_loael_studi": meta.get(
                    "semua_noael_loael_studi", "N/A"
                ),
                "daftar_studi_dan_referensi": meta.get(
                    "daftar_studi_dan_referensi", "N/A"
                ),
            },
        })

    return cas_results