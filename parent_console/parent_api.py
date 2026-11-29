"""Separate expiring credentials for parent devices; child tokens never authorize parents."""
import hashlib
import secrets
import sqlite3
import time

class ParentCredentials:
    def __init__(self,path):
        self.db=sqlite3.connect(path,check_same_thread=False)
        self.db.execute('CREATE TABLE IF NOT EXISTS parents(id TEXT PRIMARY KEY, digest TEXT UNIQUE NOT NULL, expires REAL NOT NULL, revoked INTEGER NOT NULL DEFAULT 0)')
        self.code=None;self.deadline=0;self.attempts=0
    def begin(self):
        self.code=secrets.token_hex(4).upper();self.deadline=time.monotonic()+300;self.attempts=0
        return self.code
    def pair(self,code):
        self.attempts+=1
        if not isinstance(code,str) or self.code is None or self.attempts>10 or time.monotonic()>self.deadline or not secrets.compare_digest(code,self.code):raise PermissionError('Invalid or expired parent code')
        self.code=None;token=secrets.token_urlsafe(32);identifier=secrets.token_hex(16);expires=time.time()+30*86400
        with self.db:self.db.execute('INSERT INTO parents VALUES(?,?,?,0)',(identifier,hashlib.sha256(token.encode()).hexdigest(),expires))
        return {'token':token,'parentId':identifier,'expiresAt':int(expires)}
    def require(self,token):
        if not isinstance(token,str) or len(token)>256:raise PermissionError('Parent authorization required')
        digest=hashlib.sha256(token.encode()).hexdigest()
        row=self.db.execute('SELECT id,expires,revoked FROM parents WHERE digest=?',(digest,)).fetchone()
        if not row or row[2] or row[1]<=time.time():raise PermissionError('Parent authorization required')
        return row[0]
    def revoke(self,identifier):
        with self.db:self.db.execute('UPDATE parents SET revoked=1 WHERE id=?',(identifier,))
    def close(self):self.db.close()
