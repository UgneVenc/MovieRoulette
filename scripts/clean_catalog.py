from pathlib import Path
import re

root = Path(__file__).resolve().parents[1]
path = root / "docker/db-init/010_movie_catalog.sql"

sql = path.read_text(encoding="utf-8-sig")

tables = ["genres", "movies", "movie_genres"]
sections = []

for table in tables:
    pattern = (
        r"^-- Table structure for table `"
        + table
        + r"`\n.*?^UNLOCK TABLES;"
    )

    match = re.search(pattern, sql, re.MULTILINE | re.DOTALL)

    if not match:
        raise RuntimeError(f"Nerasta lentelė: {table}")

    sections.append(match.group())

backup = root / "movie_catalog_backup.sql"

if not backup.exists():
    backup.write_text(sql, encoding="utf-8")

header = """
USE movieroulette;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
"""

footer = """
SET FOREIGN_KEY_CHECKS = 1;
"""

path.write_text(
    header + "\n\n".join(sections) + footer,
    encoding="utf-8"
)

print("Filmų katalogas sutvarkytas.")
print("Paliktos lentelės:", ", ".join(tables))
print("Atsarginė kopija:", backup)