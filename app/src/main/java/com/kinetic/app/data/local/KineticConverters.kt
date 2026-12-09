package com.kinetic.app.data.local

import androidx.room.TypeConverter
import com.kinetic.app.domain.model.AmbientSoundscape
import com.kinetic.app.domain.model.NodeStatus
import com.kinetic.app.domain.model.NodeType
import com.kinetic.app.domain.model.RelicArchetype
import com.kinetic.app.domain.model.RelicTier

class KineticConverters {
    @TypeConverter
    fun fromNodeType(value: NodeType): String = value.name

    @TypeConverter
    fun toNodeType(raw: String): NodeType = NodeType.valueOf(raw)

    @TypeConverter
    fun fromNodeStatus(value: NodeStatus): String = value.name

    @TypeConverter
    fun toNodeStatus(raw: String): NodeStatus = NodeStatus.valueOf(raw)

    @TypeConverter
    fun fromAmbientSoundscape(value: AmbientSoundscape): String = value.name

    @TypeConverter
    fun toAmbientSoundscape(raw: String): AmbientSoundscape = AmbientSoundscape.valueOf(raw)

    @TypeConverter
    fun fromRelicArchetype(value: RelicArchetype): String = value.name

    @TypeConverter
    fun toRelicArchetype(raw: String): RelicArchetype = RelicArchetype.valueOf(raw)

    @TypeConverter
    fun fromRelicTier(value: RelicTier): String = value.name

    @TypeConverter
    fun toRelicTier(raw: String): RelicTier = RelicTier.valueOf(raw)
}
