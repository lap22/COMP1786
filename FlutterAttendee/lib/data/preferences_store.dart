import 'package:shared_preferences/shared_preferences.dart';

abstract class PreferencesStore {
  Future<String?> readDatabaseUrl();
  Future<void> saveDatabaseUrl(String value);
  Future<Set<String>> readFavourites(String databaseUrl);
  Future<void> saveFavourites(String databaseUrl, Set<String> ids);
}

class DevicePreferencesStore implements PreferencesStore {
  DevicePreferencesStore({SharedPreferencesAsync? preferences})
    : _preferences = preferences ?? SharedPreferencesAsync();
  final SharedPreferencesAsync _preferences;
  String _favouriteKey(String url) =>
      'favourites.v1.${Uri.encodeComponent(url)}';

  @override
  Future<String?> readDatabaseUrl() =>
      _preferences.getString('firebase.database.url');

  @override
  Future<void> saveDatabaseUrl(String value) =>
      _preferences.setString('firebase.database.url', value);

  @override
  Future<Set<String>> readFavourites(String databaseUrl) async =>
      (await _preferences.getStringList(_favouriteKey(databaseUrl)) ?? [])
          .toSet();

  @override
  Future<void> saveFavourites(String databaseUrl, Set<String> ids) =>
      _preferences.setStringList(
        _favouriteKey(databaseUrl),
        ids.toList()..sort(),
      );
}
