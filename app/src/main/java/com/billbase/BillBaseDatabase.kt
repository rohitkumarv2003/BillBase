package com.billbase

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

@Database(
    entities = [
        MemberEntity::class,
        EventEntity::class,
        EventMemberEntity::class,
        BillEntity::class,
        BillShareEntity::class,
        PaymentEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class BillBaseDatabase : RoomDatabase() {

    abstract fun memberDao(): MemberDao

    abstract fun eventDao(): EventDao

    abstract fun billDao(): BillDao

    abstract fun paymentDao(): PaymentDao

    companion object {

        @Volatile
        private var instance: BillBaseDatabase? = null

        // Keep the earlier upgrade path.
        private val MIGRATION_1_2 = object : Migration(1, 2) {

            override fun migrate(
                database: SupportSQLiteDatabase
            ) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `startDate` INTEGER NOT NULL,
                        `endDate` INTEGER NOT NULL,
                        `closed` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `event_members` (
                        `eventId` INTEGER NOT NULL,
                        `memberId` INTEGER NOT NULL,
                        `active` INTEGER NOT NULL,

                        PRIMARY KEY (`eventId`, `memberId`),

                        FOREIGN KEY (`eventId`)
                            REFERENCES `events` (`id`)
                            ON UPDATE NO ACTION
                            ON DELETE CASCADE,

                        FOREIGN KEY (`memberId`)
                            REFERENCES `members` (`id`)
                            ON UPDATE NO ACTION
                            ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                        `index_event_members_memberId`
                    ON `event_members` (`memberId`)
                    """.trimIndent()
                )
            }
        }

        // New upgrade: add expenses and their individual shares.
        private val MIGRATION_2_3 = object : Migration(2, 3) {

            override fun migrate(
                database: SupportSQLiteDatabase
            ) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bills` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `eventId` INTEGER NOT NULL,
                        `payerId` INTEGER NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `date` INTEGER NOT NULL,
                        `splitWithAll` INTEGER NOT NULL,

                        FOREIGN KEY (`eventId`)
                            REFERENCES `events` (`id`)
                            ON UPDATE NO ACTION
                            ON DELETE CASCADE,

                        FOREIGN KEY (`payerId`)
                            REFERENCES `members` (`id`)
                            ON UPDATE NO ACTION
                            ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                        `index_bills_eventId`
                    ON `bills` (`eventId`)
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                        `index_bills_payerId`
                    ON `bills` (`payerId`)
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bill_shares` (
                        `billId` INTEGER NOT NULL,
                        `memberId` INTEGER NOT NULL,
                        `amountPaise` INTEGER NOT NULL,

                        PRIMARY KEY (`billId`, `memberId`),

                        FOREIGN KEY (`billId`)
                            REFERENCES `bills` (`id`)
                            ON UPDATE NO ACTION
                            ON DELETE CASCADE,

                        FOREIGN KEY (`memberId`)
                            REFERENCES `members` (`id`)
                            ON UPDATE NO ACTION
                            ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                        `index_bill_shares_memberId`
                    ON `bill_shares` (`memberId`)
                    """.trimIndent()
                )
            }
        }

        fun getInstance(
            context: Context
        ): BillBaseDatabase {
            return instance ?: synchronized(this) {
                instance ?: createDatabase(
                    context.applicationContext
                ).also { database ->
                    instance = database
                }
            }
        }

        private fun createDatabase(
            context: Context
        ): BillBaseDatabase {
            val databaseFile = File(
                context.noBackupFilesDir,
                "billbase.db"
            )

            return Room.databaseBuilder(
                context,
                BillBaseDatabase::class.java,
                databaseFile.absolutePath
            )
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4
                )
                .build()
        }
    }
}