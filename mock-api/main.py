"""API gateway/local demo for mobile connectivity. Persistent SQLite CRUD."""
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field
import sqlite3
app=FastAPI(title='Ventas y Distribución API',version='2.0.0')
DB='ventas_api.db'
def db():
 c=sqlite3.connect(DB); c.row_factory=sqlite3.Row
 c.execute('CREATE TABLE IF NOT EXISTS clients(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,rut TEXT UNIQUE NOT NULL,phone TEXT,email TEXT,address TEXT)')
 c.execute('CREATE TABLE IF NOT EXISTS products(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,sku TEXT UNIQUE NOT NULL,price REAL NOT NULL,stock INTEGER NOT NULL)')
 c.execute('CREATE TABLE IF NOT EXISTS orders(id INTEGER PRIMARY KEY AUTOINCREMENT,client TEXT NOT NULL,product TEXT NOT NULL,quantity INTEGER NOT NULL,status TEXT NOT NULL,priority TEXT NOT NULL)')
 c.execute('CREATE TABLE IF NOT EXISTS deliveries(id INTEGER PRIMARY KEY AUTOINCREMENT,order_id INTEGER,driver TEXT,vehicle TEXT,branch TEXT,location TEXT,schedule TEXT,status TEXT)')
 return c
class ClientIn(BaseModel): name:str; rut:str; phone:str=''; email:str=''; address:str=''
class ProductIn(BaseModel): name:str; sku:str; price:float=Field(ge=0); stock:int=Field(ge=0)
class OrderIn(BaseModel): client:str; product:str; quantity:int=Field(gt=0); status:str='Pendiente'; priority:str='Normal'
@app.get('/health')
def health(): return {'message':'API Ventas y Distribución disponible','status':'ok'}
@app.get('/clients')
def clients():
 with db() as c: return [dict(x) for x in c.execute('SELECT * FROM clients ORDER BY id DESC')]
@app.post('/clients')
def create_client(x:ClientIn):
 try:
  with db() as c: cur=c.execute('INSERT INTO clients(name,rut,phone,email,address) VALUES(?,?,?,?,?)',(x.name,x.rut,x.phone,x.email,x.address)); i=cur.lastrowid
 except sqlite3.IntegrityError: raise HTTPException(409,'RUT duplicado')
 return {'id':i,**x.model_dump()}
@app.put('/clients/{cid}')
def update_client(cid:int,x:ClientIn):
 with db() as c: cur=c.execute('UPDATE clients SET name=?,rut=?,phone=?,email=?,address=? WHERE id=?',(x.name,x.rut,x.phone,x.email,x.address,cid))
 if not cur.rowcount: raise HTTPException(404,'Cliente no encontrado')
 return {'id':cid,**x.model_dump()}
@app.delete('/clients/{cid}')
def delete_client(cid:int):
 with db() as c: cur=c.execute('DELETE FROM clients WHERE id=?',(cid,))
 if not cur.rowcount: raise HTTPException(404,'Cliente no encontrado')
 return {'message':'Cliente eliminado'}
@app.get('/products')
def products():
 with db() as c: return [dict(x) for x in c.execute('SELECT * FROM products')]
@app.post('/products')
def create_product(x:ProductIn):
 try:
  with db() as c: cur=c.execute('INSERT INTO products(name,sku,price,stock) VALUES(?,?,?,?)',(x.name,x.sku,x.price,x.stock)); i=cur.lastrowid
 except sqlite3.IntegrityError: raise HTTPException(409,'SKU duplicado')
 return {'id':i,**x.model_dump()}
@app.get('/orders')
def orders():
 with db() as c: return [dict(x) for x in c.execute('SELECT * FROM orders ORDER BY id DESC')]
@app.post('/orders')
def create_order(x:OrderIn):
 with db() as c: cur=c.execute('INSERT INTO orders(client,product,quantity,status,priority) VALUES(?,?,?,?,?)',(x.client,x.product,x.quantity,x.status,x.priority)); i=cur.lastrowid
 return {'id':i,**x.model_dump()}
@app.get('/deliveries')
def deliveries():
 with db() as c: return [dict(x) for x in c.execute('SELECT * FROM deliveries ORDER BY id DESC')]
