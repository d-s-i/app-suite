package app.local.audiobook.acceptance;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

/** Test-APK fixture control only. Not packaged in the production application. */
public final class FixtureControlProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }
    @Override public Bundle call(String method, String arg, Bundle extras) {
        if ("setUnavailable".equals(method) && "Voyage.m4a".equals(arg)) {
            getContext().getSharedPreferences("fixtures", Context.MODE_PRIVATE).edit()
                .putBoolean("hidden:Voyage.m4a", extras != null && extras.getBoolean("hidden")).commit();
            return Bundle.EMPTY;
        }
        throw new UnsupportedOperationException("Unknown fixture control: " + method);
    }
    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order) { throw new UnsupportedOperationException(); }
    @Override public String getType(Uri uri) { throw new UnsupportedOperationException(); }
    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String selection, String[] args) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { throw new UnsupportedOperationException(); }
}
