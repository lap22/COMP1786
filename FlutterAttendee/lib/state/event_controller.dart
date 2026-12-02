import 'package:flutter/foundation.dart';

import '../data/firebase_repository.dart';
import '../data/preferences_store.dart';
import '../models/event_record.dart';

class EventController extends ChangeNotifier {
  EventController({required this.repository, required this.preferences});
  final EventRepository repository;
  final PreferencesStore preferences;

  String databaseUrl = courseworkDatabaseUrl;
  List<EventRecord> events = [];
  Set<String> _favourites = {};
  String nameFilter = '';
  DateTime? dateFilter;
  bool favouritesOnly = false;
  bool loading = true;
  bool savingFavourite = false;
  String? loadError;
  String? actionError;
  DateTime? lastUpdated;
  bool _disposed = false;

  void _changed() {
    if (!_disposed) notifyListeners();
  }

  Future<void> initialise() async {
    try {
      databaseUrl = normaliseDatabaseUrl(
        await preferences.readDatabaseUrl() ?? courseworkDatabaseUrl,
      );
      _favourites = await preferences.readFavourites(databaseUrl);
    } catch (_) {
      databaseUrl = courseworkDatabaseUrl;
      actionError =
          'Saved settings could not be read. Default Firebase is in use.';
    }
    loading = false;
    await refresh();
  }

  Future<void> refresh() async {
    if (loading || _disposed) return;
    loading = true;
    loadError = null;
    _changed();
    try {
      final loaded = await repository.load(databaseUrl);
      if (_disposed) return;
      events = loaded;
      lastUpdated = DateTime.now();
    } on CatalogException catch (error) {
      loadError = error.message;
    } catch (_) {
      loadError = 'Could not load events. Please retry.';
    } finally {
      loading = false;
      _changed();
    }
  }

  bool isFavourite(String id) => _favourites.contains(id);

  Future<void> toggleFavourite(String id) async {
    if (savingFavourite || _disposed) return;
    savingFavourite = true;
    actionError = null;
    _changed();
    final next = {..._favourites};
    if (!next.remove(id)) next.add(id);
    try {
      await preferences.saveFavourites(databaseUrl, next);
      if (!_disposed) _favourites = next;
    } catch (_) {
      actionError = 'The favourite could not be saved. Please try again.';
    } finally {
      savingFavourite = false;
      _changed();
    }
  }

  Future<bool> changeDatabase(String address) async {
    if (loading || savingFavourite) return false;
    try {
      final next = normaliseDatabaseUrl(address);
      final favourites = await preferences.readFavourites(next);
      await preferences.saveDatabaseUrl(next);
      databaseUrl = next;
      _favourites = favourites;
      events = [];
      lastUpdated = null;
      nameFilter = '';
      dateFilter = null;
      favouritesOnly = false;
      actionError = null;
      await refresh();
      return true;
    } on CatalogException catch (error) {
      actionError = error.message;
    } catch (_) {
      actionError = 'The connection setting could not be saved.';
    }
    _changed();
    return false;
  }

  List<EventRecord> get filteredEvents => events
      .where((event) {
        return event.name.toLowerCase().contains(
              nameFilter.trim().toLowerCase(),
            ) &&
            (dateFilter == null ||
                (event.date.year == dateFilter!.year &&
                    event.date.month == dateFilter!.month &&
                    event.date.day == dateFilter!.day)) &&
            (!favouritesOnly || isFavourite(event.cloudId));
      })
      .toList(growable: false);

  void filterName(String value) {
    nameFilter = value;
    _changed();
  }

  void filterDate(DateTime? value) {
    dateFilter = value;
    _changed();
  }

  void filterFavourites(bool value) {
    favouritesOnly = value;
    _changed();
  }

  void clearFilters() {
    nameFilter = '';
    dateFilter = null;
    favouritesOnly = false;
    _changed();
  }

  void dismissActionError() {
    actionError = null;
    _changed();
  }

  @override
  void dispose() {
    _disposed = true;
    repository.close();
    super.dispose();
  }
}
