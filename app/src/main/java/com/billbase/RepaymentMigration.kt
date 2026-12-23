package com.billbase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_3_4 = object : Migration(3, 4) {

    override fun migrate(
        database: SupportSQLiteDatabase
    ) {
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `payments` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `eventId` INTEGER NOT NULL,
                `fromMemberId` INTEGER NOT NULL,
                `toMemberId` INTEGER NOT NULL,
                `amountPaise` INTEGER NOT NULL,
                `name` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `date` INTEGER NOT NULL,

                FOREIGN KEY (`eventId`)
                    REFERENCES `events` (`id`)
                    ON UPDATE NO ACTION
                    ON DELETE CASCADE,

                FOREIGN KEY (`fromMemberId`)
                    REFERENCES `members` (`id`)
                    ON UPDATE NO ACTION
                    ON DELETE RESTRICT,

                FOREIGN KEY (`toMemberId`)
                    REFERENCES `members` (`id`)
                    ON UPDATE NO ACTION
                    ON DELETE RESTRICT
            )
            """.trimIndent()
        )

        database.execSQL(
            """
            CREATE INDEX IF NOT EXISTS
                `index_payments_eventId`
            ON `payments` (`eventId`)
            """.trimIndent()
        )

        database.execSQL(
            """
            CREATE INDEX IF NOT EXISTS
                `index_payments_fromMemberId`
            ON `payments` (`fromMemberId`)
            """.trimIndent()
        )

        database.execSQL(
            """
            CREATE INDEX IF NOT EXISTS
                `index_payments_toMemberId`
            ON `payments` (`toMemberId`)
            """.trimIndent()
        )
    }
}