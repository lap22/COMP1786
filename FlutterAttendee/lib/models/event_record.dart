/// Public catalog models. Administrative email/phone are intentionally absent.
class SessionRecord {
  const SessionRecord({
    required this.id,
    required this.name,
    required this.time,
    required this.type,
    this.speaker = '',
    this.room = '',
    this.description = '',
  });

  final String id;
  final String name;
  final String time;
  final String type;
  final String speaker;
  final String room;
  final String description;

  factory SessionRecord.fromJson(String id, Map<String, dynamic> json) {
    final time = requiredText(json, 'time');
    if (!RegExp(r'^([01]\d|2[0-3]):[0-5]\d$').hasMatch(time)) {
      throw const FormatException('Invalid session time.');
    }
    return SessionRecord(
      id: id,
      name: requiredText(json, 'name'),
      time: time,
      type: requiredText(json, 'type'),
      speaker: optionalText(json, 'speaker'),
      room: optionalText(json, 'room'),
      description: optionalText(json, 'description'),
    );
  }
}

class EventRecord {
  const EventRecord({
    required this.id,
    required this.source,
    required this.name,
    required this.date,
    required this.location,
    required this.organiser,
    required this.type,
    required this.status,
    required this.sessions,
    this.description = '',
  });

  final String id;
  final String source;
  final String name;
  final DateTime date;
  final String location;
  final String organiser;
  final String type;
  final String status;
  final String description;
  final List<SessionRecord> sessions;

  String get cloudId => '$source:$id';
  String get displayDate => formatDate(date);

  factory EventRecord.fromJson(
    String source,
    String id,
    Map<String, dynamic> json,
  ) {
    final date = parseDate(requiredText(json, 'date'));
    final sessions = <SessionRecord>[];
    final rawSessions = json['sessions'];
    if (rawSessions != null) {
      if (rawSessions is! Map<String, dynamic>) {
        throw const FormatException('Expected sessions keyed by ID.');
      }
      for (final entry in rawSessions.entries) {
        if (entry.value is! Map<String, dynamic>) {
          throw const FormatException('Invalid session record.');
        }
        sessions.add(SessionRecord.fromJson(entry.key, entry.value));
      }
      sessions.sort((a, b) => a.time.compareTo(b.time));
    }
    return EventRecord(
      id: id,
      source: source,
      name: requiredText(json, 'name'),
      date: date,
      location: requiredText(json, 'location'),
      organiser: requiredText(json, 'organiser'),
      type: requiredText(json, 'type'),
      status: requiredText(json, 'status'),
      description: optionalText(json, 'description'),
      sessions: List.unmodifiable(sessions),
    );
  }
}

String requiredText(Map<String, dynamic> json, String key) {
  final value = json[key];
  if (value is! String || value.trim().isEmpty) {
    throw FormatException('Missing or invalid $key.');
  }
  return value;
}

String optionalText(Map<String, dynamic> json, String key) {
  final value = json[key];
  if (value == null) return '';
  if (value is! String) throw FormatException('Invalid $key.');
  return value;
}

DateTime parseDate(String input) {
  if (!RegExp(r'^\d{4}-\d{2}-\d{2}$').hasMatch(input)) {
    throw const FormatException('Expected YYYY-MM-DD.');
  }
  final parts = input.split('-').map(int.parse).toList();
  final date = DateTime(parts[0], parts[1], parts[2]);
  if (date.year != parts[0] || date.month != parts[1] || date.day != parts[2]) {
    throw const FormatException('Invalid calendar date.');
  }
  return date;
}

String formatDate(DateTime date) =>
    '${date.day.toString().padLeft(2, '0')}/'
    '${date.month.toString().padLeft(2, '0')}/${date.year}';
