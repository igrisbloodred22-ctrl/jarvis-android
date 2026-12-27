package com.jarvis.family.data.database;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class CommandRuleDao_Impl implements CommandRuleDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<CommandRuleEntity> __insertionAdapterOfCommandRuleEntity;

  private final EntityDeletionOrUpdateAdapter<CommandRuleEntity> __deletionAdapterOfCommandRuleEntity;

  public CommandRuleDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfCommandRuleEntity = new EntityInsertionAdapter<CommandRuleEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `command_rules` (`id`,`displayName`,`triggerPhrases`,`description`,`permissionKey`,`allowedProfileIds`,`ownerOnly`,`requiresConfirmation`,`enabled`) VALUES (?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final CommandRuleEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getDisplayName());
        statement.bindString(3, entity.getTriggerPhrases());
        statement.bindString(4, entity.getDescription());
        statement.bindString(5, entity.getPermissionKey());
        statement.bindString(6, entity.getAllowedProfileIds());
        final int _tmp = entity.getOwnerOnly() ? 1 : 0;
        statement.bindLong(7, _tmp);
        final int _tmp_1 = entity.getRequiresConfirmation() ? 1 : 0;
        statement.bindLong(8, _tmp_1);
        final int _tmp_2 = entity.getEnabled() ? 1 : 0;
        statement.bindLong(9, _tmp_2);
      }
    };
    this.__deletionAdapterOfCommandRuleEntity = new EntityDeletionOrUpdateAdapter<CommandRuleEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `command_rules` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final CommandRuleEntity entity) {
        statement.bindString(1, entity.getId());
      }
    };
  }

  @Override
  public Object upsert(final CommandRuleEntity entity,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfCommandRuleEntity.insert(entity);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object upsertAll(final List<CommandRuleEntity> entities,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfCommandRuleEntity.insert(entities);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final CommandRuleEntity entity,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfCommandRuleEntity.handle(entity);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<CommandRuleEntity>> observeAll() {
    final String _sql = "SELECT * FROM command_rules ORDER BY displayName ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"command_rules"}, new Callable<List<CommandRuleEntity>>() {
      @Override
      @NonNull
      public List<CommandRuleEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfDisplayName = CursorUtil.getColumnIndexOrThrow(_cursor, "displayName");
          final int _cursorIndexOfTriggerPhrases = CursorUtil.getColumnIndexOrThrow(_cursor, "triggerPhrases");
          final int _cursorIndexOfDescription = CursorUtil.getColumnIndexOrThrow(_cursor, "description");
          final int _cursorIndexOfPermissionKey = CursorUtil.getColumnIndexOrThrow(_cursor, "permissionKey");
          final int _cursorIndexOfAllowedProfileIds = CursorUtil.getColumnIndexOrThrow(_cursor, "allowedProfileIds");
          final int _cursorIndexOfOwnerOnly = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerOnly");
          final int _cursorIndexOfRequiresConfirmation = CursorUtil.getColumnIndexOrThrow(_cursor, "requiresConfirmation");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final List<CommandRuleEntity> _result = new ArrayList<CommandRuleEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final CommandRuleEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpDisplayName;
            _tmpDisplayName = _cursor.getString(_cursorIndexOfDisplayName);
            final String _tmpTriggerPhrases;
            _tmpTriggerPhrases = _cursor.getString(_cursorIndexOfTriggerPhrases);
            final String _tmpDescription;
            _tmpDescription = _cursor.getString(_cursorIndexOfDescription);
            final String _tmpPermissionKey;
            _tmpPermissionKey = _cursor.getString(_cursorIndexOfPermissionKey);
            final String _tmpAllowedProfileIds;
            _tmpAllowedProfileIds = _cursor.getString(_cursorIndexOfAllowedProfileIds);
            final boolean _tmpOwnerOnly;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfOwnerOnly);
            _tmpOwnerOnly = _tmp != 0;
            final boolean _tmpRequiresConfirmation;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfRequiresConfirmation);
            _tmpRequiresConfirmation = _tmp_1 != 0;
            final boolean _tmpEnabled;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp_2 != 0;
            _item = new CommandRuleEntity(_tmpId,_tmpDisplayName,_tmpTriggerPhrases,_tmpDescription,_tmpPermissionKey,_tmpAllowedProfileIds,_tmpOwnerOnly,_tmpRequiresConfirmation,_tmpEnabled);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getAll(final Continuation<? super List<CommandRuleEntity>> $completion) {
    final String _sql = "SELECT * FROM command_rules ORDER BY displayName ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<CommandRuleEntity>>() {
      @Override
      @NonNull
      public List<CommandRuleEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfDisplayName = CursorUtil.getColumnIndexOrThrow(_cursor, "displayName");
          final int _cursorIndexOfTriggerPhrases = CursorUtil.getColumnIndexOrThrow(_cursor, "triggerPhrases");
          final int _cursorIndexOfDescription = CursorUtil.getColumnIndexOrThrow(_cursor, "description");
          final int _cursorIndexOfPermissionKey = CursorUtil.getColumnIndexOrThrow(_cursor, "permissionKey");
          final int _cursorIndexOfAllowedProfileIds = CursorUtil.getColumnIndexOrThrow(_cursor, "allowedProfileIds");
          final int _cursorIndexOfOwnerOnly = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerOnly");
          final int _cursorIndexOfRequiresConfirmation = CursorUtil.getColumnIndexOrThrow(_cursor, "requiresConfirmation");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final List<CommandRuleEntity> _result = new ArrayList<CommandRuleEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final CommandRuleEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpDisplayName;
            _tmpDisplayName = _cursor.getString(_cursorIndexOfDisplayName);
            final String _tmpTriggerPhrases;
            _tmpTriggerPhrases = _cursor.getString(_cursorIndexOfTriggerPhrases);
            final String _tmpDescription;
            _tmpDescription = _cursor.getString(_cursorIndexOfDescription);
            final String _tmpPermissionKey;
            _tmpPermissionKey = _cursor.getString(_cursorIndexOfPermissionKey);
            final String _tmpAllowedProfileIds;
            _tmpAllowedProfileIds = _cursor.getString(_cursorIndexOfAllowedProfileIds);
            final boolean _tmpOwnerOnly;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfOwnerOnly);
            _tmpOwnerOnly = _tmp != 0;
            final boolean _tmpRequiresConfirmation;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfRequiresConfirmation);
            _tmpRequiresConfirmation = _tmp_1 != 0;
            final boolean _tmpEnabled;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp_2 != 0;
            _item = new CommandRuleEntity(_tmpId,_tmpDisplayName,_tmpTriggerPhrases,_tmpDescription,_tmpPermissionKey,_tmpAllowedProfileIds,_tmpOwnerOnly,_tmpRequiresConfirmation,_tmpEnabled);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
