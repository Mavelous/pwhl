INSERT INTO seasons (season_id, title, season_type) VALUES
(10, '2026–27 Preseason', 'Preseason'),
(11, '2026–27 Regular Season', 'Regular Season')
ON CONFLICT (season_id) DO NOTHING;

INSERT INTO teams (team_number, short_name, full_name, top_color, bottom_color) VALUES
(10, 'DET', 'Detroit', '#000000', '#C0C0C0'),
(11, 'HAM', 'Hamilton', '#F1A40E', '#64111D'),
(12, 'VGS', 'Vegas', '#717237', '#FAAC2E'),
(13, 'SAN', 'San Jose', '#F69245', '#0774CE')
ON CONFLICT (team_number) DO NOTHING;
