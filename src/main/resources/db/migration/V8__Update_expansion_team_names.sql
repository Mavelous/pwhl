UPDATE teams
SET full_name = CASE short_name
    WHEN 'DET' THEN 'Detroit Clutch'
    WHEN 'HAM' THEN 'Hamilton Havoc'
    WHEN 'VGS' THEN 'Vegas Vanguards'
    WHEN 'SAN' THEN 'San Jose Sea Lions'
END
WHERE short_name IN ('DET', 'HAM', 'VGS', 'SAN');
