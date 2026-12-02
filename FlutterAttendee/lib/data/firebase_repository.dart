import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import '../models/event_record.dart';

const courseworkDatabaseUrl =
    'https://comp1786-events-261118-a7c9-default-rtdb.asia-southeast1.firebasedatabase.app';

class CatalogException implements Exception {
  const CatalogException(this.message);
  final String message;
  @override
  String toString() => message;
}

String normaliseDatabaseUrl(String input) {
  final uri = Uri.tryParse(input.trim());
  if (uri == null ||
      uri.scheme != 'https' ||
      uri.userInfo.isNotEmpty ||
      uri.hasQuery ||
      uri.hasFragment ||
      uri.port != 443 ||
      (uri.path.isNotEmpty && uri.path != '/') ||
      !(uri.host.endsWith('.firebasedatabase.app') ||
          uri.host.endsWith('.firebaseio.com'))) {
    throw const CatalogException(
      'Enter the HTTPS root URL of a Firebase Realtime Database.',
    );
  }
  return uri.replace(path: '').toString();
}

abstract class EventRepository {
  Future<List<EventRecord>> load(String databaseUrl);
  void close();
}

class FirebaseEventRepository implements EventRepository {
  FirebaseEventRepository({http.Client? client})
    : _client = client ?? http.Client();
  final http.Client _client;

  @override
  Future<List<EventRecord>> load(String databaseUrl) async {
    final root = normaliseDatabaseUrl(databaseUrl);
    try {
      final response = await _client
          .get(Uri.parse('$root/catalog.json'))
          .timeout(const Duration(seconds: 20));
      if (response.statusCode == 401 || response.statusCode == 403) {
        throw const CatalogException(
          'Firebase denied access to the public event catalog. '
          'Ask the organiser to check the database rules.',
        );
      }
      if (response.statusCode != 200) {
        throw CatalogException(
          'The event service returned HTTP ${response.statusCode}. Please retry.',
        );
      }
      return parseCatalog(jsonDecode(utf8.decode(response.bodyBytes)));
    } on CatalogException {
      rethrow;
    } on FormatException {
      throw const CatalogException(
        'The event data could not be read. Ask the organiser to check it.',
      );
    } on TimeoutException {
      throw const CatalogException(
        'The connection timed out. Check your internet connection and retry.',
      );
    } catch (_) {
      throw const CatalogException(
        'Could not connect to Firebase. Check your internet connection and retry.',
      );
    }
  }

  @override
  void close() => _client.close();
}

List<EventRecord> parseCatalog(dynamic catalog) {
  if (catalog == null) return [];
  if (catalog is! Map<String, dynamic>) {
    throw const FormatException('Expected a catalog keyed by device source.');
  }
  final records = <EventRecord>[];
  for (final source in catalog.entries) {
    if (source.value is! Map<String, dynamic>) {
      throw const FormatException('Invalid source snapshot.');
    }
    final events = source.value['events'];
    // Firebase removes empty maps; a snapshot with owner/revision only is valid.
    if (events == null) continue;
    if (events is! Map<String, dynamic>) {
      throw const FormatException('Expected events keyed by ID.');
    }
    for (final event in events.entries) {
      if (event.value is! Map<String, dynamic>) {
        throw const FormatException('Invalid event record.');
      }
      records.add(EventRecord.fromJson(source.key, event.key, event.value));
    }
  }
  records.sort((a, b) {
    final byDate = a.date.compareTo(b.date);
    return byDate != 0
        ? byDate
        : a.name.toLowerCase().compareTo(b.name.toLowerCase());
  });
  return List.unmodifiable(records);
}
