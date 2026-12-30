"""Run from repository root. Exercise the list and chart SQL on isolated SQLite rows."""
import re
import sqlite3
from pathlib import Path

db = sqlite3.connect(":memory:")
folder = Path("core/database/src/commonMain/sqldelight/com/kazemieh/database")
for name in ("Category", "Source", "Person", "Tag", "Transaction", "TransactionPerson", "TransactionTag"):
    db.execute((folder / (name + ".sq")).read_text().split(";")[0])
db.executescript("""
INSERT INTO source(id,name,type) VALUES(1,'A',1),(2,'B',1);
INSERT INTO category(id,name,type) VALUES(1,'C',2),(2,'D',1);
INSERT INTO person(id,name) VALUES(1,'P'),(2,'Q');
INSERT INTO tag(id,name) VALUES(1,'T'),(2,'U');
INSERT INTO transactions(id,amount,categoryId,sourceId,timeStamp,type,syncStatus) VALUES
(1,100,1,1,10,2,0),(2,120,1,1,11,2,0),(3,150,1,2,12,2,0),
(4,200,2,1,13,1,0),(5,100,1,1,20,2,0),(6,100,1,1,15,2,2);
INSERT INTO transaction_person SELECT id,1 FROM transactions;
INSERT INTO transaction_tag SELECT id,CASE WHEN id=2 THEN 2 ELSE 1 END FROM transactions;
INSERT INTO transaction_tag VALUES(1,2);
""")
sql = (folder / "Transaction.sq").read_text()


def query(name, args):
    statement = sql.split(name + ":")[1].split(";")[0]
    # Expand SQLDelight collection bindings for the one-ID selections in this fixture.
    statement = re.sub(r"IN :(\w+Ids)\b", r"IN (:\1)", statement)
    return list(db.execute(statement, args))


def check(args, ids, total):
    rows = query("getAllTransactionsFiltered", args)
    sums = query("observeCategorySumsByFilter", args)
    assert [row[0] for row in rows] == ids, rows
    assert sum(row[1] for row in rows) == sum(row[2] for row in sums) == total, sums


base = dict(type=2, fromTimestamp=10, toTimestamp=20, minAmount=100, maxAmount=150,
            query=None, limit=20, offset=0)
for entity in ("source", "category", "person", "tag"):
    base[entity + "IdsSize"] = base[entity + "Ids"] = 1
check(base, [1], 100)
check(dict(base, tagIdsSize=0), [2, 1], 220)
check(dict(base, personIds=2), [], 0)
check(dict(base, fromTimestamp=20, toTimestamp=10), [], 0)
check(dict(base, minAmount=200), [], 0)
check(dict(base, type=None, sourceIdsSize=0, categoryIdsSize=0, personIdsSize=0,
           tagIdsSize=0, minAmount=None, maxAmount=None), [4, 3, 2, 1], 570)
print("6 list and category-sum SQL scenarios passed")
