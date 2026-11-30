INSERT INTO games (title, description) VALUES
('Star Harvest', 'Grow crops on distant planets and ship them across the galaxy.'),
('Dungeon Drift', 'A roguelike where the dungeon rearranges itself every turn.'),
('Pixel Racers', 'Retro arcade racing with sixteen tracks and ghost replays.'),
('Mystic Tides', 'Sail between islands and uncover the legends of the sea.'),
('Block Fortress', 'Build a castle and defend it against waves of raiders.'),
('Neon Runner', 'A fast cyberpunk platformer with one-button controls.'),
('Cafe Tycoon', 'Run a small cafe and grow it into a chain.'),
('Shadow Heist', 'A stealth puzzle game about robbing impossible vaults.'),
('Summit Climb', 'Co-op mountain climbing with ropes, pitons and physics.')
ON CONFLICT (title) DO NOTHING;
