from typing import Optional, Dict, Any, List
from app.rag.vector_store import get_neetcode_collection


def get_problem_by_slug(slug: str) -> Optional[Dict[str, Any]]:
    normalized_slug = slug.strip().lower().replace("_", "-")
    collection = get_neetcode_collection()
    res = collection.get(ids=[normalized_slug])

    if not res["ids"]:
        return None

    meta = res["metadatas"][0]
    return {
        "slug": normalized_slug,
        "title": meta.get("title", ""),
        "category": meta.get("category", ""),
        "difficulty": meta.get("difficulty", "Medium"),
        "solution_code": meta.get("solution_code", ""),
        "content": res["documents"][0] if res["documents"] else "",
    }


def search_related_concepts(
    query: str,
    n_results: int = 2,
    exclude_slug: Optional[str] = None,
) -> List[Dict[str, Any]]:
    collection = get_neetcode_collection()
    normalized_exclude = exclude_slug.strip().lower().replace("_", "-") if exclude_slug else None
    fetch_k = n_results + (2 if normalized_exclude else 0)

    res = collection.query(query_texts=[query], n_results=fetch_k)

    results = []
    if not res["ids"] or not res["ids"][0]:
        return results

    for i, doc_id in enumerate(res["ids"][0]):
        if normalized_exclude and doc_id == normalized_exclude:
            continue
        meta = res["metadatas"][0][i]
        raw_doc = res["documents"][0][i] or ""
        results.append({
            "id": doc_id,
            "title": meta.get("title", ""),
            "category": meta.get("category", ""),
            "document": raw_doc[:600],
            "distance": res["distances"][0][i] if "distances" in res and res["distances"] else None,
        })
        if len(results) >= n_results:
            break
    return results