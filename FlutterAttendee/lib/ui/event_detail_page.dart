import 'package:material_ui/material_ui.dart';

import '../models/event_record.dart';
import '../state/event_controller.dart';

class EventDetailPage extends StatelessWidget {
  const EventDetailPage({
    super.key,
    required this.event,
    required this.controller,
  });
  final EventRecord event;
  final EventController controller;

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: controller,
    builder: (context, _) => Scaffold(
      appBar: AppBar(title: const Text('Event details')),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(20),
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 800),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    event.name,
                    style: Theme.of(context).textTheme.headlineMedium,
                  ),
                  const SizedBox(height: 12),
                  Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      Chip(label: Text(event.type)),
                      Chip(label: Text(event.status)),
                    ],
                  ),
                  const SizedBox(height: 12),
                  _info(Icons.calendar_month, event.displayDate),
                  _info(Icons.place_outlined, event.location),
                  _info(Icons.groups_outlined, 'By ${event.organiser}'),
                  const SizedBox(height: 16),
                  FilledButton.icon(
                    key: const Key('favourite-detail'),
                    onPressed: controller.savingFavourite
                        ? null
                        : () => controller.toggleFavourite(event.cloudId),
                    icon: Icon(
                      controller.isFavourite(event.cloudId)
                          ? Icons.favorite
                          : Icons.favorite_border,
                    ),
                    label: Text(
                      controller.isFavourite(event.cloudId)
                          ? 'Remove favourite'
                          : 'Save favourite',
                    ),
                  ),
                  if (controller.actionError != null)
                    Padding(
                      padding: const EdgeInsets.only(top: 12),
                      child: Text(
                        controller.actionError!,
                        style: TextStyle(
                          color: Theme.of(context).colorScheme.error,
                        ),
                      ),
                    ),
                  if (event.description.isNotEmpty) ...[
                    const SizedBox(height: 24),
                    Text(
                      'About this event',
                      style: Theme.of(context).textTheme.titleLarge,
                    ),
                    const SizedBox(height: 8),
                    SelectableText(event.description),
                  ],
                  const SizedBox(height: 28),
                  Text(
                    'Sessions (${event.sessions.length})',
                    style: Theme.of(context).textTheme.titleLarge,
                  ),
                  const SizedBox(height: 12),
                  if (event.sessions.isEmpty)
                    const Text('No sessions have been announced yet.'),
                  for (final session in event.sessions)
                    Card(
                      margin: const EdgeInsets.only(bottom: 12),
                      child: Padding(
                        padding: const EdgeInsets.all(20),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              '${session.time}  ${session.name}',
                              style: Theme.of(context).textTheme.titleMedium,
                            ),
                            const SizedBox(height: 8),
                            Text(
                              [
                                session.type,
                                if (session.speaker.isNotEmpty) session.speaker,
                                if (session.room.isNotEmpty) session.room,
                              ].join(' · '),
                            ),
                            if (session.description.isNotEmpty) ...[
                              const SizedBox(height: 10),
                              Text(session.description),
                            ],
                          ],
                        ),
                      ),
                    ),
                ],
              ),
            ),
          ),
        ),
      ),
    ),
  );

  Widget _info(IconData icon, String text) => Padding(
    padding: const EdgeInsets.only(bottom: 10),
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(icon, size: 22),
        const SizedBox(width: 10),
        Expanded(child: Text(text)),
      ],
    ),
  );
}
