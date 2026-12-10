package com.example.saferoute

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ContactDbHelper(context: Context) :
    SQLiteOpenHelper(context, "SafeRouteDB", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(
            "CREATE TABLE contacts (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT," +
                    "phone TEXT)"
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        db.execSQL("DROP TABLE IF EXISTS contacts")
        onCreate(db)
    }

    fun addContact(name: String, phone: String): Boolean {

        val db = writableDatabase

        val values = ContentValues()
        values.put("name", name)
        values.put("phone", phone)

        return db.insert("contacts", null, values) != -1L
    }

    fun getContacts(): ArrayList<Triple<Int, String, String>> {

        val list = ArrayList<Triple<Int, String, String>>()
        val db = readableDatabase

        val cursor = db.rawQuery("SELECT * FROM contacts", null)

        while (cursor.moveToNext()) {

            val id = cursor.getInt(0)
            val name = cursor.getString(1)
            val phone = cursor.getString(2)

            list.add(Triple(id, name, phone))
        }

        cursor.close()

        return list
    }

    fun deleteContact(id: Int) {

        writableDatabase.delete(
            "contacts",
            "id=?",
            arrayOf(id.toString())
        )
    }
}