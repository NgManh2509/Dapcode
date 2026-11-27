import os
import re
from pathlib import Path
from typing import List, Dict, Any

def clean_category_name(folder_name: str) -> str:
    return re.sub(r"^\d+\.\s*", "", folder_name).strip()


def generate_slug(title: str) -> str:
    s = re.sub(r"([a-z0-9])([A-Z])", r"\1-\2", title)
    s = re.sub(r"[^a-zA-Z0-9\s-]", "", s)
    s = re.sub(r"[\s_]+", "-", s)
    return s.strip("-").lower()

def extract_title_and_slug(raw_line: str, fallback_stem: str) -> tuple[str, str]:
    line = raw_line.lstrip("#").strip()

    link_match = re.search(r"\[([^\]]+)\]\((https?://[^)]+)\)", line)
    if link_match:
        display_text = link_match.group(1).strip()
        url = link_match.group(2).strip()
        title = re.sub(r"^\d+\.\s*", "", display_text).strip()

        lc_slug = re.search(r"leetcode\.com/problems/([a-z0-9-]+)", url, re.IGNORECASE)
        slug = lc_slug.group(1).lower() if lc_slug else generate_slug(title)
        return title, slug

    title = re.sub(r"^\d+\.\s*", "", line).strip() or fallback_stem
    return title, generate_slug(title)

def split_statement_and_solution(content: str) -> tuple[str, str]:
    code_pattern = re.compile(r"```(?:java|python|python3|cpp|c\+\+)\s*\n(.*?)```", re.DOTALL | re.IGNORECASE)
    matches = list(code_pattern.finditer(content))
    solution_code = matches[-1].group(1).strip() if matches else ""
    statement_only = code_pattern.sub("", content).strip()
    return statement_only, solution_code

def parse_markdown_file(file_path: Path, category: str) -> Dict[str, Any]:
    with open(file_path, "r", encoding="utf-8") as f:
        content = f.read()

    lines = [l for l in content.strip().split("\n") if l.strip()]
    raw_first = lines[0] if lines else file_path.stem
    title, slug = extract_title_and_slug(raw_first, file_path.stem)

    difficulty = "Medium"
    for diff in ["Easy", "Medium", "Hard"]:
        if re.search(rf"\b{diff}\b", content[:250]):
            difficulty = diff
            break

    statement_only, solution_code = split_statement_and_solution(content)
    document_text = f"Problem: {title}\nCategory: {category}\nDifficulty: {difficulty}\n\n{statement_only}"

    return {
        "id": slug,
        "slug": slug,
        "title": title,
        "category": category,
        "difficulty": difficulty,
        "text": document_text,
        "solution_code": solution_code,
        "source": str(file_path),
    }

def load_all_neetcode_problems(base_dir: str) -> List[Dict[str, Any]]:
    problems = []
    base_path = Path(base_dir)
    seen_ids = set()

    for category_dir in sorted(base_path.iterdir()):
        if not category_dir.is_dir() or category_dir.name.startswith("."):
            continue

        category_name = clean_category_name(category_dir.name)
        for md_file in sorted(category_dir.glob("*.md")):
            if md_file.name.lower() == "readme.md":
                continue
            try:
                problem_data = parse_markdown_file(md_file, category_name)
                if problem_data["id"] and problem_data["id"] not in seen_ids:
                    seen_ids.add(problem_data["id"])
                    problems.append(problem_data)
            except Exception as e:
                print(f"Lỗi khi đọc file {md_file}: {e}")
    return problems