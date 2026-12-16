from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field
import sqlite3
app=FastAPI(title='Catalog Microservice',version='1.0.0'); DB='catalog.db'
def conn():
 c=sqlite3.connect(DB); c.row_factory=sqlite3.Row; c.execute('CREATE TABLE IF NOT EXISTS products(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,sku TEXT UNIQUE NOT NULL,price REAL NOT NULL,stock INTEGER NOT NULL)'); return c
class ProductIn(BaseModel): name:str; sku:str; price:float=Field(ge=0); stock:int=Field(ge=0)
@app.get('/health')
def health(): return {'service':'catalog','status':'ok'}
@app.get('/products')
def list_products():
 with conn() as c: return [dict(x) for x in c.execute('SELECT * FROM products ORDER BY name')]
@app.post('/products')
def create_product(p:ProductIn):
 try:
  with conn() as c: cur=c.execute('INSERT INTO products(name,sku,price,stock) VALUES(?,?,?,?)',(p.name,p.sku,p.price,p.stock)); i=cur.lastrowid
 except sqlite3.IntegrityError: raise HTTPException(409,'SKU duplicado')
 return {'id':i,**p.model_dump()}
@app.put('/products/{pid}')
def update_product(pid:int,p:ProductIn):
 with conn() as c: cur=c.execute('UPDATE products SET name=?,sku=?,price=?,stock=? WHERE id=?',(p.name,p.sku,p.price,p.stock,pid))
 if not cur.rowcount: raise HTTPException(404,'Producto no encontrado')
 return {'id':pid,**p.model_dump()}
@app.delete('/products/{pid}')
def delete_product(pid:int):
 with conn() as c: cur=c.execute('DELETE FROM products WHERE id=?',(pid,))
 if not cur.rowcount: raise HTTPException(404,'Producto no encontrado')
 return {'message':'Producto eliminado'}
