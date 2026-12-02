import 'package:material_ui/material_ui.dart';

import 'data/firebase_repository.dart';
import 'data/preferences_store.dart';
import 'state/event_controller.dart';
import 'ui/home_page.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(
    EventAttendeeApp(
      controller: EventController(
        repository: FirebaseEventRepository(),
        preferences: DevicePreferencesStore(),
      ),
    ),
  );
}

class EventAttendeeApp extends StatelessWidget {
  const EventAttendeeApp({super.key, required this.controller});
  final EventController controller;

  @override
  Widget build(BuildContext context) => MaterialApp(
    title: 'Event Attendee',
    debugShowCheckedModeBanner: false,
    theme: ThemeData(
      useMaterial3: true,
      colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xff2459a6)),
      scaffoldBackgroundColor: const Color(0xfff5f7fc),
      inputDecorationTheme: const InputDecorationTheme(
        border: OutlineInputBorder(),
        filled: true,
        fillColor: Colors.white,
      ),
    ),
    home: HomePage(controller: controller),
  );
}
