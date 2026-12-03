package ru.study.task4

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Book(val id: Long, val title: String, val author: String, val year: Int)

class BookDatabase(context: Context) : SQLiteOpenHelper(context, "library.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE books(id INTEGER PRIMARY KEY,title TEXT NOT NULL,author TEXT NOT NULL,publication_year INTEGER NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {}

    fun replace(books: List<Book>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("books", null, null)
            books.forEach { b ->
                db.insertOrThrow(
                    "books",
                    null,
                    ContentValues().apply {
                        put("id", b.id)
                        put("title", b.title)
                        put("author", b.author)
                        put("publication_year", b.year)
                    },
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun all(): List<Book> =
        readableDatabase
            .rawQuery("SELECT id,title,author,publication_year FROM books ORDER BY id", null)
            .use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(
                        Book(
                            cursor.getLong(0),
                            cursor.getString(1),
                            cursor.getString(2),
                            cursor.getInt(3),
                        )
                    )
                }
            }
}
