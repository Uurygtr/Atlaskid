import sqlite3
import pytest
from parent_console.migration import import_family

def test_import_preserves_source_and_existing_database(tmp_path):
    source=tmp_path/'old';data=source/'data';(data/'lan').mkdir(parents=True)
    (data/'family.json').write_text('{"test":true}');(data/'lan'/'cert.pem').write_text('test certificate')
    db=sqlite3.connect(data/'lan'/'test.sqlite3');db.execute('CREATE TABLE x(v TEXT)');db.execute('INSERT INTO x VALUES(?)',('saved',));db.commit();db.close()
    target=tmp_path/'new';import_family(source,target,check_listener=False)
    assert (data/'family.json').read_text()==(target/'data'/'family.json').read_text()
    conn=sqlite3.connect(target/'data'/'lan'/'test.sqlite3');assert conn.execute('SELECT v FROM x').fetchone()==('saved',);conn.close()
    with pytest.raises(FileExistsError):import_family(source,target,check_listener=False)
    assert (data/'lan'/'cert.pem').read_text()=='test certificate'

def test_import_rejects_missing_or_nested_sources(tmp_path):
    with pytest.raises(ValueError):import_family(tmp_path/'missing',tmp_path/'dest',check_listener=False)
    source=tmp_path/'old';(source/'data').mkdir(parents=True)
    with pytest.raises(ValueError):import_family(source,source/'data'/'dest',check_listener=False)
