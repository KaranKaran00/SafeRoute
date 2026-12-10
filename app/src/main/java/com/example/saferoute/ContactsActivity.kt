package com.example.saferoute

import android.os.Bundle
import android.widget.*
import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AppCompatActivity

class ContactsActivity : AppCompatActivity() {

    private lateinit var db: ContactDbHelper
    private lateinit var contactList: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_contacts)

        db = ContactDbHelper(this)

        val edtName = findViewById<EditText>(R.id.edtName)
        val edtPhone = findViewById<EditText>(R.id.edtPhone)
        val btnAdd = findViewById<Button>(R.id.btnAdd)

        contactList = findViewById(R.id.contactList)

        // Add Contact
        btnAdd.setOnClickListener {

            val name = edtName.text.toString().trim()
            val phone = edtPhone.text.toString().trim()

            if (name.isEmpty() || phone.isEmpty()) {

                Toast.makeText(
                    this,
                    "Please enter all details",
                    Toast.LENGTH_SHORT
                ).show()

            } else if (!phone.matches(Regex("^\\+?[0-9]{10,15}$"))) {

                Toast.makeText(
                    this,
                    "Enter a valid phone number",
                    Toast.LENGTH_SHORT
                ).show()

            } else {

                if (db.addContact(name, phone)) {

                    Toast.makeText(
                        this,
                        "Contact Added Successfully",
                        Toast.LENGTH_SHORT
                    ).show()

                    edtName.text.clear()
                    edtPhone.text.clear()

                    displayContacts()
                }
            }
        }

        displayContacts()
    }

    // Display Saved Contacts
    private fun displayContacts() {

        contactList.removeAllViews()

        val contacts = db.getContacts()

        for (contact in contacts) {

            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.setPadding(5, 10, 5, 10)

            // Contact Details
            val details = TextView(this)

            details.text = "${contact.second}\n${contact.third}"
            details.textSize = 15f
            details.setTextColor(0xFF172B4D.toInt())

            details.layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )

            // Call Button
            val btnCall = Button(this)

            btnCall.text = "Call"

            btnCall.setOnClickListener {

                val intent = Intent(
                    Intent.ACTION_DIAL,
                    Uri.parse("tel:${contact.third}")
                )

                startActivity(intent)
            }

            // Delete Button
            val btnDelete = Button(this)

            btnDelete.text = "Delete"

            btnDelete.setOnClickListener {

                db.deleteContact(contact.first)

                Toast.makeText(
                    this,
                    "Contact Deleted",
                    Toast.LENGTH_SHORT
                ).show()

                displayContacts()
            }

            row.addView(details)
            row.addView(btnCall)
            row.addView(btnDelete)

            contactList.addView(row)
        }
    }
}