package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EncryptedMessageEntity::class,
        SmartDeviceEntity::class,
        DeviceGroupEntity::class,
        SceneEntity::class,
        LocalNlpModelEntity::class,
        CustomCommandEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MayaDatabase : RoomDatabase() {
    abstract fun mayaDao(): MayaDao

    companion object {
        @Volatile
        private var INSTANCE: MayaDatabase? = null

        fun getInstance(context: Context): MayaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MayaDatabase::class.java,
                    "maya_encrypted_vault.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun seedDefaultsIfEmpty(dao: MayaDao) {
            if (dao.countDevices() == 0) {
                dao.insertDevices(
                    listOf(
                        SmartDeviceEntity(
                            name = "Cove Lights",
                            room = "Living Room",
                            type = DeviceType.LIGHT.name,
                            isOn = true,
                            level = 68,
                            colorPreset = "Warm",
                            protocol = "Matter Local",
                            nodeAddress = "MT-0x104A",
                            firmwareVersion = "1.3.4",
                            signalDbm = -48
                        ),
                        SmartDeviceEntity(
                            name = "Console Accent",
                            room = "Living Room",
                            type = DeviceType.LIGHT.name,
                            isOn = true,
                            level = 45,
                            colorPreset = "Cyan",
                            protocol = "Matter Local",
                            nodeAddress = "MT-0x104B",
                            firmwareVersion = "1.3.4",
                            signalDbm = -51
                        ),
                        SmartDeviceEntity(
                            name = "Main Thermostat",
                            room = "Living Room",
                            type = DeviceType.THERMOSTAT.name,
                            isOn = true,
                            level = 100,
                            targetTemp = 70,
                            colorPreset = "Eco",
                            protocol = "Thread Local",
                            nodeAddress = "TH-0x0812",
                            firmwareVersion = "2.1.0",
                            signalDbm = -44
                        ),
                        SmartDeviceEntity(
                            name = "Window Blinds",
                            room = "Living Room",
                            type = DeviceType.BLINDS.name,
                            isOn = true,
                            level = 30,
                            protocol = "Zigbee Local",
                            nodeAddress = "ZB-0xA4F2",
                            firmwareVersion = "3.0.1",
                            signalDbm = -61
                        ),
                        SmartDeviceEntity(
                            name = "Front Door Lock",
                            room = "Entry",
                            type = DeviceType.LOCK.name,
                            isOn = true,
                            level = 100,
                            isLocked = true,
                            protocol = "Matter Local",
                            nodeAddress = "MT-0x208C",
                            firmwareVersion = "1.5.0",
                            signalDbm = -56
                        ),
                        SmartDeviceEntity(
                            name = "Garage Door Lock",
                            room = "Entry",
                            type = DeviceType.LOCK.name,
                            isOn = true,
                            level = 100,
                            isLocked = true,
                            protocol = "Thread Local",
                            nodeAddress = "TH-0x091F",
                            firmwareVersion = "1.2.9",
                            signalDbm = -63
                        ),
                        SmartDeviceEntity(
                            name = "Bedside Lamp",
                            room = "Bedroom",
                            type = DeviceType.LIGHT.name,
                            isOn = false,
                            level = 25,
                            colorPreset = "Amber",
                            protocol = "Zigbee Local",
                            nodeAddress = "ZB-0xB21D",
                            firmwareVersion = "2.4.1",
                            signalDbm = -58
                        ),
                        SmartDeviceEntity(
                            name = "Ceiling Fan",
                            room = "Bedroom",
                            type = DeviceType.FAN.name,
                            isOn = false,
                            level = 40,
                            protocol = "Zigbee Local",
                            nodeAddress = "ZB-0xC70E",
                            firmwareVersion = "2.0.5",
                            signalDbm = -60
                        ),
                        SmartDeviceEntity(
                            name = "Desk Lightbar",
                            room = "Studio",
                            type = DeviceType.LIGHT.name,
                            isOn = true,
                            level = 85,
                            colorPreset = "Daylight",
                            protocol = "Matter Local",
                            nodeAddress = "MT-0x3014",
                            firmwareVersion = "1.4.2",
                            signalDbm = -46
                        ),
                        SmartDeviceEntity(
                            name = "Coffee Maker",
                            room = "Kitchen",
                            type = DeviceType.PLUG.name,
                            isOn = false,
                            level = 100,
                            protocol = "Zigbee Local",
                            nodeAddress = "ZB-0xD118",
                            firmwareVersion = "1.9.0",
                            signalDbm = -55
                        )
                    )
                )
                dao.insertScenes(
                    listOf(
                        SceneEntity(
                            name = "Good Morning",
                            subtitle = "Bright lights, open blinds",
                            iconName = "wb_sunny",
                            actionSummary = "Lights 90% · Blinds 100% · Coffee On · 71°F"
                        ),
                        SceneEntity(
                            name = "Focus Mode",
                            subtitle = "Studio crisp daylight",
                            iconName = "bolt",
                            actionSummary = "Desk Light 100% · Living dimmed · 69°F"
                        ),
                        SceneEntity(
                            name = "Movie Night",
                            subtitle = "Soft amber & closed blinds",
                            iconName = "movie",
                            actionSummary = "Cove 20% · Accent Cyan · Blinds 0%"
                        ),
                        SceneEntity(
                            name = "Away Secure",
                            subtitle = "Lock doors & eco climate",
                            iconName = "shield",
                            actionSummary = "All locks secured · Lights off · 66°F Eco"
                        )
                    )
                )
            }

            if (dao.countGroups() == 0) {
                val allDevices = dao.getAllDevicesOnce()
                val allLights = allDevices.filter { it.type == DeviceType.LIGHT.name }.map { it.id }
                val eveningIds = allDevices.filter {
                    it.room == "Living Room" && (it.type == DeviceType.LIGHT.name || it.type == DeviceType.BLINDS.name)
                }.map { it.id }
                val securityIds = allDevices.filter { it.type == DeviceType.LOCK.name }.map { it.id }
                val zigbeeIds = allDevices.filter { it.protocol.startsWith("Zigbee") }.map { it.id }

                dao.insertGroups(
                    listOf(
                        DeviceGroupEntity(
                            name = "All Lighting",
                            room = "Whole Home",
                            protocolSummary = "Matter · Zigbee",
                            deviceIdsCsv = allLights.joinToString(","),
                            iconName = "lightbulb"
                        ),
                        DeviceGroupEntity(
                            name = "Evening Ambience",
                            room = "Living Room",
                            protocolSummary = "Matter · Zigbee",
                            deviceIdsCsv = eveningIds.joinToString(","),
                            iconName = "auto_awesome"
                        ),
                        DeviceGroupEntity(
                            name = "Security Perimeter",
                            room = "Entry",
                            protocolSummary = "Matter · Thread",
                            deviceIdsCsv = securityIds.joinToString(","),
                            iconName = "shield"
                        ),
                        DeviceGroupEntity(
                            name = "Zigbee Mesh",
                            room = "Whole Home",
                            protocolSummary = "Zigbee 3.0",
                            deviceIdsCsv = zigbeeIds.joinToString(","),
                            iconName = "hub"
                        )
                    )
                )
            }

            if (dao.countCustomCommands() == 0) {
                dao.insertCustomCommands(
                    listOf(
                        CustomCommandEntity(
                            triggerPhrase = "study time",
                            actionType = "SCENE",
                            actionTarget = "Focus Mode"
                        ),
                        CustomCommandEntity(
                            triggerPhrase = "wifi on koro",
                            actionType = "OPEN_APP",
                            actionTarget = "wifi"
                        )
                    )
                )
            }
        }
    }
}
