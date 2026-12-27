package com.jarvis.family.data.database;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Long;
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
public final class FamilyProfileDao_Impl implements FamilyProfileDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<FamilyProfileEntity> __insertionAdapterOfFamilyProfileEntity;

  private final EntityDeletionOrUpdateAdapter<FamilyProfileEntity> __deletionAdapterOfFamilyProfileEntity;

  private final EntityDeletionOrUpdateAdapter<FamilyProfileEntity> __updateAdapterOfFamilyProfileEntity;

  private final SharedSQLiteStatement __preparedStmtOfDeleteNonOwners;

  public FamilyProfileDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfFamilyProfileEntity = new EntityInsertionAdapter<FamilyProfileEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `family_profiles` (`id`,`name`,`relationship`,`linkedContactId`,`linkedContactName`,`nicknames`,`enabled`,`isOwner`,`voiceEnrolled`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final FamilyProfileEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getRelationship());
        if (entity.getLinkedContactId() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getLinkedContactId());
        }
        if (entity.getLinkedContactName() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getLinkedContactName());
        }
        statement.bindString(6, entity.getNicknames());
        final int _tmp = entity.getEnabled() ? 1 : 0;
        statement.bindLong(7, _tmp);
        final int _tmp_1 = entity.isOwner() ? 1 : 0;
        statement.bindLong(8, _tmp_1);
        final int _tmp_2 = entity.getVoiceEnrolled() ? 1 : 0;
        statement.bindLong(9, _tmp_2);
        statement.bindLong(10, entity.getCreatedAt());
      }
    };
    this.__deletionAdapterOfFamilyProfileEntity = new EntityDeletionOrUpdateAdapter<FamilyProfileEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `family_profiles` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final FamilyProfileEntity entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__updateAdapterOfFamilyProfileEntity = new EntityDeletionOrUpdateAdapter<FamilyProfileEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `family_profiles` SET `id` = ?,`name` = ?,`relationship` = ?,`linkedContactId` = ?,`linkedContactName` = ?,`nicknames` = ?,`enabled` = ?,`isOwner` = ?,`voiceEnrolled` = ?,`createdAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final FamilyProfileEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getRelationship());
        if (entity.getLinkedContactId() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getLinkedContactId());
        }
        if (entity.getLinkedContactName() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getLinkedContactName());
        }
        statement.bindString(6, entity.getNicknames());
        final int _tmp = entity.getEnabled() ? 1 : 0;
        statement.bindLong(7, _tmp);
        final int _tmp_1 = entity.isOwner() ? 1 : 0;
        statement.bindLong(8, _tmp_1);
        final int _tmp_2 = entity.getVoiceEnrolled() ? 1 : 0;
        statement.bindLong(9, _tmp_2);
        statement.bindLong(10, entity.getCreatedAt());
        statement.bindLong(11, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteNonOwners = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM family_profiles WHERE isOwner = 0";
        return _query;
      }
    };
  }

  @Override
  public Object upsert(final FamilyProfileEntity entity,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfFamilyProfileEntity.insertAndReturnId(entity);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final FamilyProfileEntity entity,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfFamilyProfileEntity.handle(entity);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final FamilyProfileEntity entity,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfFamilyProfileEntity.handle(entity);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteNonOwners(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteNonOwners.acquire();
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteNonOwners.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<FamilyProfileEntity>> observeAll() {
    final String _sql = "SELECT * FROM family_profiles ORDER BY isOwner DESC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"family_profiles"}, new Callable<List<FamilyProfileEntity>>() {
      @Override
      @NonNull
      public List<FamilyProfileEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfRelationship = CursorUtil.getColumnIndexOrThrow(_cursor, "relationship");
          final int _cursorIndexOfLinkedContactId = CursorUtil.getColumnIndexOrThrow(_cursor, "linkedContactId");
          final int _cursorIndexOfLinkedContactName = CursorUtil.getColumnIndexOrThrow(_cursor, "linkedContactName");
          final int _cursorIndexOfNicknames = CursorUtil.getColumnIndexOrThrow(_cursor, "nicknames");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final int _cursorIndexOfIsOwner = CursorUtil.getColumnIndexOrThrow(_cursor, "isOwner");
          final int _cursorIndexOfVoiceEnrolled = CursorUtil.getColumnIndexOrThrow(_cursor, "voiceEnrolled");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final List<FamilyProfileEntity> _result = new ArrayList<FamilyProfileEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final FamilyProfileEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpRelationship;
            _tmpRelationship = _cursor.getString(_cursorIndexOfRelationship);
            final String _tmpLinkedContactId;
            if (_cursor.isNull(_cursorIndexOfLinkedContactId)) {
              _tmpLinkedContactId = null;
            } else {
              _tmpLinkedContactId = _cursor.getString(_cursorIndexOfLinkedContactId);
            }
            final String _tmpLinkedContactName;
            if (_cursor.isNull(_cursorIndexOfLinkedContactName)) {
              _tmpLinkedContactName = null;
            } else {
              _tmpLinkedContactName = _cursor.getString(_cursorIndexOfLinkedContactName);
            }
            final String _tmpNicknames;
            _tmpNicknames = _cursor.getString(_cursorIndexOfNicknames);
            final boolean _tmpEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp != 0;
            final boolean _tmpIsOwner;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsOwner);
            _tmpIsOwner = _tmp_1 != 0;
            final boolean _tmpVoiceEnrolled;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfVoiceEnrolled);
            _tmpVoiceEnrolled = _tmp_2 != 0;
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _item = new FamilyProfileEntity(_tmpId,_tmpName,_tmpRelationship,_tmpLinkedContactId,_tmpLinkedContactName,_tmpNicknames,_tmpEnabled,_tmpIsOwner,_tmpVoiceEnrolled,_tmpCreatedAt);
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
  public Object getAll(final Continuation<? super List<FamilyProfileEntity>> $completion) {
    final String _sql = "SELECT * FROM family_profiles ORDER BY isOwner DESC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<FamilyProfileEntity>>() {
      @Override
      @NonNull
      public List<FamilyProfileEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfRelationship = CursorUtil.getColumnIndexOrThrow(_cursor, "relationship");
          final int _cursorIndexOfLinkedContactId = CursorUtil.getColumnIndexOrThrow(_cursor, "linkedContactId");
          final int _cursorIndexOfLinkedContactName = CursorUtil.getColumnIndexOrThrow(_cursor, "linkedContactName");
          final int _cursorIndexOfNicknames = CursorUtil.getColumnIndexOrThrow(_cursor, "nicknames");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final int _cursorIndexOfIsOwner = CursorUtil.getColumnIndexOrThrow(_cursor, "isOwner");
          final int _cursorIndexOfVoiceEnrolled = CursorUtil.getColumnIndexOrThrow(_cursor, "voiceEnrolled");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final List<FamilyProfileEntity> _result = new ArrayList<FamilyProfileEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final FamilyProfileEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpRelationship;
            _tmpRelationship = _cursor.getString(_cursorIndexOfRelationship);
            final String _tmpLinkedContactId;
            if (_cursor.isNull(_cursorIndexOfLinkedContactId)) {
              _tmpLinkedContactId = null;
            } else {
              _tmpLinkedContactId = _cursor.getString(_cursorIndexOfLinkedContactId);
            }
            final String _tmpLinkedContactName;
            if (_cursor.isNull(_cursorIndexOfLinkedContactName)) {
              _tmpLinkedContactName = null;
            } else {
              _tmpLinkedContactName = _cursor.getString(_cursorIndexOfLinkedContactName);
            }
            final String _tmpNicknames;
            _tmpNicknames = _cursor.getString(_cursorIndexOfNicknames);
            final boolean _tmpEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp != 0;
            final boolean _tmpIsOwner;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsOwner);
            _tmpIsOwner = _tmp_1 != 0;
            final boolean _tmpVoiceEnrolled;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfVoiceEnrolled);
            _tmpVoiceEnrolled = _tmp_2 != 0;
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _item = new FamilyProfileEntity(_tmpId,_tmpName,_tmpRelationship,_tmpLinkedContactId,_tmpLinkedContactName,_tmpNicknames,_tmpEnabled,_tmpIsOwner,_tmpVoiceEnrolled,_tmpCreatedAt);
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

  @Override
  public Object getById(final long id,
      final Continuation<? super FamilyProfileEntity> $completion) {
    final String _sql = "SELECT * FROM family_profiles WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<FamilyProfileEntity>() {
      @Override
      @Nullable
      public FamilyProfileEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfRelationship = CursorUtil.getColumnIndexOrThrow(_cursor, "relationship");
          final int _cursorIndexOfLinkedContactId = CursorUtil.getColumnIndexOrThrow(_cursor, "linkedContactId");
          final int _cursorIndexOfLinkedContactName = CursorUtil.getColumnIndexOrThrow(_cursor, "linkedContactName");
          final int _cursorIndexOfNicknames = CursorUtil.getColumnIndexOrThrow(_cursor, "nicknames");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final int _cursorIndexOfIsOwner = CursorUtil.getColumnIndexOrThrow(_cursor, "isOwner");
          final int _cursorIndexOfVoiceEnrolled = CursorUtil.getColumnIndexOrThrow(_cursor, "voiceEnrolled");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final FamilyProfileEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpRelationship;
            _tmpRelationship = _cursor.getString(_cursorIndexOfRelationship);
            final String _tmpLinkedContactId;
            if (_cursor.isNull(_cursorIndexOfLinkedContactId)) {
              _tmpLinkedContactId = null;
            } else {
              _tmpLinkedContactId = _cursor.getString(_cursorIndexOfLinkedContactId);
            }
            final String _tmpLinkedContactName;
            if (_cursor.isNull(_cursorIndexOfLinkedContactName)) {
              _tmpLinkedContactName = null;
            } else {
              _tmpLinkedContactName = _cursor.getString(_cursorIndexOfLinkedContactName);
            }
            final String _tmpNicknames;
            _tmpNicknames = _cursor.getString(_cursorIndexOfNicknames);
            final boolean _tmpEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp != 0;
            final boolean _tmpIsOwner;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsOwner);
            _tmpIsOwner = _tmp_1 != 0;
            final boolean _tmpVoiceEnrolled;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfVoiceEnrolled);
            _tmpVoiceEnrolled = _tmp_2 != 0;
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new FamilyProfileEntity(_tmpId,_tmpName,_tmpRelationship,_tmpLinkedContactId,_tmpLinkedContactName,_tmpNicknames,_tmpEnabled,_tmpIsOwner,_tmpVoiceEnrolled,_tmpCreatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getOwner(final Continuation<? super FamilyProfileEntity> $completion) {
    final String _sql = "SELECT * FROM family_profiles WHERE isOwner = 1 LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<FamilyProfileEntity>() {
      @Override
      @Nullable
      public FamilyProfileEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfRelationship = CursorUtil.getColumnIndexOrThrow(_cursor, "relationship");
          final int _cursorIndexOfLinkedContactId = CursorUtil.getColumnIndexOrThrow(_cursor, "linkedContactId");
          final int _cursorIndexOfLinkedContactName = CursorUtil.getColumnIndexOrThrow(_cursor, "linkedContactName");
          final int _cursorIndexOfNicknames = CursorUtil.getColumnIndexOrThrow(_cursor, "nicknames");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final int _cursorIndexOfIsOwner = CursorUtil.getColumnIndexOrThrow(_cursor, "isOwner");
          final int _cursorIndexOfVoiceEnrolled = CursorUtil.getColumnIndexOrThrow(_cursor, "voiceEnrolled");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final FamilyProfileEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpRelationship;
            _tmpRelationship = _cursor.getString(_cursorIndexOfRelationship);
            final String _tmpLinkedContactId;
            if (_cursor.isNull(_cursorIndexOfLinkedContactId)) {
              _tmpLinkedContactId = null;
            } else {
              _tmpLinkedContactId = _cursor.getString(_cursorIndexOfLinkedContactId);
            }
            final String _tmpLinkedContactName;
            if (_cursor.isNull(_cursorIndexOfLinkedContactName)) {
              _tmpLinkedContactName = null;
            } else {
              _tmpLinkedContactName = _cursor.getString(_cursorIndexOfLinkedContactName);
            }
            final String _tmpNicknames;
            _tmpNicknames = _cursor.getString(_cursorIndexOfNicknames);
            final boolean _tmpEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp != 0;
            final boolean _tmpIsOwner;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsOwner);
            _tmpIsOwner = _tmp_1 != 0;
            final boolean _tmpVoiceEnrolled;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfVoiceEnrolled);
            _tmpVoiceEnrolled = _tmp_2 != 0;
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new FamilyProfileEntity(_tmpId,_tmpName,_tmpRelationship,_tmpLinkedContactId,_tmpLinkedContactName,_tmpNicknames,_tmpEnabled,_tmpIsOwner,_tmpVoiceEnrolled,_tmpCreatedAt);
          } else {
            _result = null;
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
