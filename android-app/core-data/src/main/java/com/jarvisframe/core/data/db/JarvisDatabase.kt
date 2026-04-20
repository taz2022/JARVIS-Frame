package com.jarvisframe.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.jarvisframe.core.data.db.dao.AttachmentDao
import com.jarvisframe.core.data.db.dao.DeviceStateDao
import com.jarvisframe.core.data.db.dao.LabelDao
import com.jarvisframe.core.data.db.dao.LocationStampDao
import com.jarvisframe.core.data.db.dao.MemoryEventDao
import com.jarvisframe.core.data.db.dao.SessionDao
import com.jarvisframe.core.data.db.dao.SnapshotDao
import com.jarvisframe.core.data.db.entity.AttachmentEntity
import com.jarvisframe.core.data.db.entity.DeviceStateEntity
import com.jarvisframe.core.data.db.entity.LabelEntity
import com.jarvisframe.core.data.db.entity.LocationStampEntity
import com.jarvisframe.core.data.db.entity.MemoryEventEntity
import com.jarvisframe.core.data.db.entity.MemoryEventLabelCrossRef
import com.jarvisframe.core.data.db.entity.SessionEntity
import com.jarvisframe.core.data.db.entity.SnapshotEntity

/**
 * Room database. Version 1 — bump the version and add a Migration every schema change.
 *
 * FTS is intentionally NOT part of v1. It lands in Phase 2 as an additive migration
 * (virtual table over memory_event.transcript + memory_event.summary), so no data
 * churn is required.
 */
@Database(
    version = 1,
    exportSchema = true,
    entities = [
        MemoryEventEntity::class,
        SessionEntity::class,
        SnapshotEntity::class,
        AttachmentEntity::class,
        LocationStampEntity::class,
        LabelEntity::class,
        MemoryEventLabelCrossRef::class,
        DeviceStateEntity::class,
    ],
)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun memoryEventDao():  MemoryEventDao
    abstract fun sessionDao():      SessionDao
    abstract fun snapshotDao():     SnapshotDao
    abstract fun attachmentDao():   AttachmentDao
    abstract fun locationStampDao(): LocationStampDao
    abstract fun labelDao():        LabelDao
    abstract fun deviceStateDao():  DeviceStateDao

    companion object {
        const val DB_NAME = "jarvis.db"
    }
}
