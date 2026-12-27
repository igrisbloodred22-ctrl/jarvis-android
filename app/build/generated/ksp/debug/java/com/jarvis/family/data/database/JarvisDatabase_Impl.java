package com.jarvis.family.data.database;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class JarvisDatabase_Impl extends JarvisDatabase {
  private volatile FamilyProfileDao _familyProfileDao;

  private volatile ContactAliasDao _contactAliasDao;

  private volatile CommandRuleDao _commandRuleDao;

  private volatile ReminderDao _reminderDao;

  private volatile VoiceEnrollmentDao _voiceEnrollmentDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(1) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `family_profiles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `relationship` TEXT NOT NULL, `linkedContactId` TEXT, `linkedContactName` TEXT, `nicknames` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `isOwner` INTEGER NOT NULL, `voiceEnrolled` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `contact_aliases` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `contactId` TEXT NOT NULL, `displayName` TEXT NOT NULL, `phoneNumber` TEXT NOT NULL, `aliases` TEXT NOT NULL, `relationship` TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `command_rules` (`id` TEXT NOT NULL, `displayName` TEXT NOT NULL, `triggerPhrases` TEXT NOT NULL, `description` TEXT NOT NULL, `permissionKey` TEXT NOT NULL, `allowedProfileIds` TEXT NOT NULL, `ownerOnly` INTEGER NOT NULL, `requiresConfirmation` INTEGER NOT NULL, `enabled` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `reminders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `scheduledAtMillis` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, `status` TEXT NOT NULL, `profileId` INTEGER, `exactScheduled` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `voice_enrollment` (`profileId` INTEGER NOT NULL, `enrolledAt` INTEGER NOT NULL, `sampleCount` INTEGER NOT NULL, `note` TEXT NOT NULL, PRIMARY KEY(`profileId`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '19753bc4207b87c3409286b3165092ce')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `family_profiles`");
        db.execSQL("DROP TABLE IF EXISTS `contact_aliases`");
        db.execSQL("DROP TABLE IF EXISTS `command_rules`");
        db.execSQL("DROP TABLE IF EXISTS `reminders`");
        db.execSQL("DROP TABLE IF EXISTS `voice_enrollment`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsFamilyProfiles = new HashMap<String, TableInfo.Column>(10);
        _columnsFamilyProfiles.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFamilyProfiles.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFamilyProfiles.put("relationship", new TableInfo.Column("relationship", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFamilyProfiles.put("linkedContactId", new TableInfo.Column("linkedContactId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFamilyProfiles.put("linkedContactName", new TableInfo.Column("linkedContactName", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFamilyProfiles.put("nicknames", new TableInfo.Column("nicknames", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFamilyProfiles.put("enabled", new TableInfo.Column("enabled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFamilyProfiles.put("isOwner", new TableInfo.Column("isOwner", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFamilyProfiles.put("voiceEnrolled", new TableInfo.Column("voiceEnrolled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFamilyProfiles.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysFamilyProfiles = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesFamilyProfiles = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoFamilyProfiles = new TableInfo("family_profiles", _columnsFamilyProfiles, _foreignKeysFamilyProfiles, _indicesFamilyProfiles);
        final TableInfo _existingFamilyProfiles = TableInfo.read(db, "family_profiles");
        if (!_infoFamilyProfiles.equals(_existingFamilyProfiles)) {
          return new RoomOpenHelper.ValidationResult(false, "family_profiles(com.jarvis.family.data.database.FamilyProfileEntity).\n"
                  + " Expected:\n" + _infoFamilyProfiles + "\n"
                  + " Found:\n" + _existingFamilyProfiles);
        }
        final HashMap<String, TableInfo.Column> _columnsContactAliases = new HashMap<String, TableInfo.Column>(6);
        _columnsContactAliases.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsContactAliases.put("contactId", new TableInfo.Column("contactId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsContactAliases.put("displayName", new TableInfo.Column("displayName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsContactAliases.put("phoneNumber", new TableInfo.Column("phoneNumber", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsContactAliases.put("aliases", new TableInfo.Column("aliases", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsContactAliases.put("relationship", new TableInfo.Column("relationship", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysContactAliases = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesContactAliases = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoContactAliases = new TableInfo("contact_aliases", _columnsContactAliases, _foreignKeysContactAliases, _indicesContactAliases);
        final TableInfo _existingContactAliases = TableInfo.read(db, "contact_aliases");
        if (!_infoContactAliases.equals(_existingContactAliases)) {
          return new RoomOpenHelper.ValidationResult(false, "contact_aliases(com.jarvis.family.data.database.ContactAliasEntity).\n"
                  + " Expected:\n" + _infoContactAliases + "\n"
                  + " Found:\n" + _existingContactAliases);
        }
        final HashMap<String, TableInfo.Column> _columnsCommandRules = new HashMap<String, TableInfo.Column>(9);
        _columnsCommandRules.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandRules.put("displayName", new TableInfo.Column("displayName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandRules.put("triggerPhrases", new TableInfo.Column("triggerPhrases", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandRules.put("description", new TableInfo.Column("description", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandRules.put("permissionKey", new TableInfo.Column("permissionKey", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandRules.put("allowedProfileIds", new TableInfo.Column("allowedProfileIds", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandRules.put("ownerOnly", new TableInfo.Column("ownerOnly", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandRules.put("requiresConfirmation", new TableInfo.Column("requiresConfirmation", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandRules.put("enabled", new TableInfo.Column("enabled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysCommandRules = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesCommandRules = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoCommandRules = new TableInfo("command_rules", _columnsCommandRules, _foreignKeysCommandRules, _indicesCommandRules);
        final TableInfo _existingCommandRules = TableInfo.read(db, "command_rules");
        if (!_infoCommandRules.equals(_existingCommandRules)) {
          return new RoomOpenHelper.ValidationResult(false, "command_rules(com.jarvis.family.data.database.CommandRuleEntity).\n"
                  + " Expected:\n" + _infoCommandRules + "\n"
                  + " Found:\n" + _existingCommandRules);
        }
        final HashMap<String, TableInfo.Column> _columnsReminders = new HashMap<String, TableInfo.Column>(7);
        _columnsReminders.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReminders.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReminders.put("scheduledAtMillis", new TableInfo.Column("scheduledAtMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReminders.put("createdAtMillis", new TableInfo.Column("createdAtMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReminders.put("status", new TableInfo.Column("status", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReminders.put("profileId", new TableInfo.Column("profileId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReminders.put("exactScheduled", new TableInfo.Column("exactScheduled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysReminders = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesReminders = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoReminders = new TableInfo("reminders", _columnsReminders, _foreignKeysReminders, _indicesReminders);
        final TableInfo _existingReminders = TableInfo.read(db, "reminders");
        if (!_infoReminders.equals(_existingReminders)) {
          return new RoomOpenHelper.ValidationResult(false, "reminders(com.jarvis.family.data.database.ReminderEntity).\n"
                  + " Expected:\n" + _infoReminders + "\n"
                  + " Found:\n" + _existingReminders);
        }
        final HashMap<String, TableInfo.Column> _columnsVoiceEnrollment = new HashMap<String, TableInfo.Column>(4);
        _columnsVoiceEnrollment.put("profileId", new TableInfo.Column("profileId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVoiceEnrollment.put("enrolledAt", new TableInfo.Column("enrolledAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVoiceEnrollment.put("sampleCount", new TableInfo.Column("sampleCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVoiceEnrollment.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysVoiceEnrollment = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesVoiceEnrollment = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoVoiceEnrollment = new TableInfo("voice_enrollment", _columnsVoiceEnrollment, _foreignKeysVoiceEnrollment, _indicesVoiceEnrollment);
        final TableInfo _existingVoiceEnrollment = TableInfo.read(db, "voice_enrollment");
        if (!_infoVoiceEnrollment.equals(_existingVoiceEnrollment)) {
          return new RoomOpenHelper.ValidationResult(false, "voice_enrollment(com.jarvis.family.data.database.VoiceEnrollmentEntity).\n"
                  + " Expected:\n" + _infoVoiceEnrollment + "\n"
                  + " Found:\n" + _existingVoiceEnrollment);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "19753bc4207b87c3409286b3165092ce", "e86dae1429ab47741a12c6c657773129");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "family_profiles","contact_aliases","command_rules","reminders","voice_enrollment");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    try {
      super.beginTransaction();
      _db.execSQL("DELETE FROM `family_profiles`");
      _db.execSQL("DELETE FROM `contact_aliases`");
      _db.execSQL("DELETE FROM `command_rules`");
      _db.execSQL("DELETE FROM `reminders`");
      _db.execSQL("DELETE FROM `voice_enrollment`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(FamilyProfileDao.class, FamilyProfileDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ContactAliasDao.class, ContactAliasDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(CommandRuleDao.class, CommandRuleDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ReminderDao.class, ReminderDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(VoiceEnrollmentDao.class, VoiceEnrollmentDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public FamilyProfileDao familyProfileDao() {
    if (_familyProfileDao != null) {
      return _familyProfileDao;
    } else {
      synchronized(this) {
        if(_familyProfileDao == null) {
          _familyProfileDao = new FamilyProfileDao_Impl(this);
        }
        return _familyProfileDao;
      }
    }
  }

  @Override
  public ContactAliasDao contactAliasDao() {
    if (_contactAliasDao != null) {
      return _contactAliasDao;
    } else {
      synchronized(this) {
        if(_contactAliasDao == null) {
          _contactAliasDao = new ContactAliasDao_Impl(this);
        }
        return _contactAliasDao;
      }
    }
  }

  @Override
  public CommandRuleDao commandRuleDao() {
    if (_commandRuleDao != null) {
      return _commandRuleDao;
    } else {
      synchronized(this) {
        if(_commandRuleDao == null) {
          _commandRuleDao = new CommandRuleDao_Impl(this);
        }
        return _commandRuleDao;
      }
    }
  }

  @Override
  public ReminderDao reminderDao() {
    if (_reminderDao != null) {
      return _reminderDao;
    } else {
      synchronized(this) {
        if(_reminderDao == null) {
          _reminderDao = new ReminderDao_Impl(this);
        }
        return _reminderDao;
      }
    }
  }

  @Override
  public VoiceEnrollmentDao voiceEnrollmentDao() {
    if (_voiceEnrollmentDao != null) {
      return _voiceEnrollmentDao;
    } else {
      synchronized(this) {
        if(_voiceEnrollmentDao == null) {
          _voiceEnrollmentDao = new VoiceEnrollmentDao_Impl(this);
        }
        return _voiceEnrollmentDao;
      }
    }
  }
}
