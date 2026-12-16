from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field
import sqlite3
app=FastAPI(title='Orders and Sales Microservice',version='1.0.0'); DB='orders.db'
def conn():
 c=sqlite3.connect(DB); c.row_factory=sqlite3.Row
 c.execute('CREATE TABLE IF NOT EXISTS orders(id INTEGER PRIMARY KEY AUTOINCREMENT,client TEXT NOT NULL,product TEXT NOT NULL,quantity INTEGER NOT NULL,status TEXT NOT NULL,priority TEXT NOT NULL)')
 c.execute('CREATE TABLE IF NOT EXISTS sales(id INTEGER PRIMARY KEY AUTOINCREMENT,client TEXT NOT NULL,total REAL NOT NULL,seller TEXT NOT NULL)'); return c
class OrderIn(BaseModel): client:str; product:str; quantity:int=Field(gt=0); status:str='Pendiente'; priority:str='Normal'
class SaleIn(BaseModel): client:str; total:float=Field(gt=0); seller:str
@app.get('/health')
def health(): return {'service':'orders-sales','status':'ok'}
@app.get('/orders')
def orders():
 with conn() as c: return [dict(x) for x in c.execute('SELECT * FROM orders ORDER BY id DESC')]
@app.post('/orders')
def create_order(o:OrderIn):
 with conn() as c: cur=c.execute('INSERT INTO orders(client,product,quantity,status,priority) VALUES(?,?,?,?,?)',(o.client,o.product,o.quantity,o.status,o.priority)); i=cur.lastrowid
 return {'id':i,**o.model_dump()}
@app.put('/orders/{oid}')
def update_order(oid:int,o:OrderIn):
 with conn() as c: cur=c.execute('UPDATE orders SET client=?,product=?,quantity=?,status=?,priority=? WHERE id=?',(o.client,o.product,o.quantity,o.status,o.priority,oid))
 if not cur.rowcount: raise HTTPException(404,'Pedido no encontrado')
 return {'id':oid,**o.model_dump()}
@app.delete('/orders/{oid}')
def delete_order(oid:int):
 with conn() as c: cur=c.execute('DELETE FROM orders WHERE id=?',(oid,))
 if not cur.rowcount: raise HTTPException(404,'Pedido no encontrado')
 return {'message':'Pedido eliminado'}
@app.get('/sales')
def sales():
 with conn() as c: return [dict(x) for x in c.execute('SELECT * FROM sales ORDER BY id DESC')]
@app.post('/sales')
def create_sale(s:SaleIn):
 with conn() as c: cur=c.execute('INSERT INTO sales(client,total,seller) VALUES(?,?,?)',(s.client,s.total,s.seller)); i=cur.lastrowid
 return {'id':i,**s.model_dump()}
