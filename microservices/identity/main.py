
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
import sqlite3

app = FastAPI(title="Identity Microservice", version="1.0.0")

DB = "identity.db"


def conn():
    c = sqlite3.connect(DB)
    c.row_factory = sqlite3.Row

    c.execute("""
        CREATE TABLE IF NOT EXISTS users (
            email TEXT PRIMARY KEY,
            full_name TEXT NOT NULL,
            role TEXT NOT NULL,
            active INTEGER NOT NULL DEFAULT 1
        )
    """)

    c.execute("""
        CREATE TABLE IF NOT EXISTS clients (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL,
            rut TEXT NOT NULL UNIQUE,
            phone TEXT DEFAULT '',
            email TEXT DEFAULT '',
            address TEXT DEFAULT ''
        )
    """)

    return c


class UserIn(BaseModel):
    email: str
    full_name: str
    role: str = "Vendedor"
    active: bool = True


class ClientIn(BaseModel):
    name: str
    rut: str
    phone: str = ""
    email: str = ""
    address: str = ""


@app.get("/health")
def health():
    return {"service": "identity", "status": "ok"}


# USUARIOS

@app.get("/users")
def users():
    with conn() as c:
        return [dict(x) for x in c.execute("SELECT * FROM users")]


@app.post("/users")
def create_user(u: UserIn):
    if u.role not in {
        "Administrador", "Supervisor", "Vendedor", "Distribuidor"
    }:
        raise HTTPException(400, "Rol no permitido")

    try:
        with conn() as c:
            c.execute(
                "INSERT INTO users VALUES(?,?,?,?)",
                (u.email.lower(), u.full_name, u.role, int(u.active))
            )
    except sqlite3.IntegrityError:
        raise HTTPException(409, "El usuario ya existe")

    return u


@app.put("/users/{email}")
def update_user(email: str, u: UserIn):
    with conn() as c:
        cur = c.execute(
            "UPDATE users SET full_name=?, role=?, active=? WHERE email=?",
            (u.full_name, u.role, int(u.active), email.lower())
        )
        if not cur.rowcount:
            raise HTTPException(404, "Usuario no encontrado")

    return u


@app.delete("/users/{email}")
def delete_user(email: str):
    with conn() as c:
        cur = c.execute(
            "DELETE FROM users WHERE email=?", (email.lower(),)
        )
        if not cur.rowcount:
            raise HTTPException(404, "Usuario no encontrado")

    return {"message": "Usuario eliminado"}


# CLIENTES

@app.get("/clients")
def get_clients():
    with conn() as c:
        return [
            dict(x)
            for x in c.execute("SELECT * FROM clients ORDER BY id DESC")
        ]


@app.post("/clients")
def create_client(client: ClientIn):
    try:
        with conn() as c:
            cur = c.execute(
                """INSERT INTO clients
                (name, rut, phone, email, address)
                VALUES (?, ?, ?, ?, ?)""",
                (
                    client.name,
                    client.rut,
                    client.phone,
                    client.email,
                    client.address
                )
            )
            client_id = cur.lastrowid

    except sqlite3.IntegrityError:
        raise HTTPException(409, "El RUT ya existe")

    return {"id": client_id, **client.model_dump()}


@app.put("/clients/{client_id}")
def update_client(client_id: int, client: ClientIn):
    try:
        with conn() as c:
            cur = c.execute(
                """UPDATE clients
                SET name=?, rut=?, phone=?, email=?, address=?
                WHERE id=?""",
                (
                    client.name,
                    client.rut,
                    client.phone,
                    client.email,
                    client.address,
                    client_id
                )
            )

            if not cur.rowcount:
                raise HTTPException(404, "Cliente no encontrado")

    except sqlite3.IntegrityError:
        raise HTTPException(409, "El RUT ya existe")

    return {"id": client_id, **client.model_dump()}


@app.delete("/clients/{client_id}")
def delete_client(client_id: int):
    with conn() as c:
        cur = c.execute(
            "DELETE FROM clients WHERE id=?", (client_id,)
        )

        if not cur.rowcount:
            raise HTTPException(404, "Cliente no encontrado")

    return {"message": "Cliente eliminado"}
