"""Validate tablet snapshots before changing persistent state."""
from datetime import date

def validate_telemetry(value):
    if not isinstance(value, dict) or type(value.get('permission')) is not bool:
        raise ValueError('Invalid telemetry permission')
    stamp = value.get('sampled_at')
    if type(stamp) is not int or stamp < 0:
        raise ValueError('Invalid sample time')
    days = value.get('days', [])
    if not isinstance(days, list) or len(days) > 7:
        raise ValueError('Invalid days')
    clean = []
    for day in days:
        date.fromisoformat(day['date'])
        apps = day['apps']
        if not isinstance(apps, list) or len(apps) > 80:
            raise ValueError('Too many apps')
        rows = []
        for app in apps:
            package, milliseconds = app['package'], app['foreground_ms']
            if not isinstance(package, str) or not 1 <= len(package) <= 240 or type(milliseconds) is not int or not 0 <= milliseconds <= 86400000:
                raise ValueError('Invalid app usage')
            rows.append({'package': package, 'foreground_ms': milliseconds})
        clean.append({'date': day['date'], 'apps': rows})
    return {'permission': value['permission'], 'sampled_at': stamp, 'timezone': str(value.get('timezone', ''))[:80], 'days': clean if value['permission'] else []}

def validate_education(value):
    if not isinstance(value, dict): raise ValueError('Invalid submission')
    result = {}
    for key, limit in [('id', 80), ('title', 120), ('answers', 6000)]:
        field = value.get(key)
        if not isinstance(field, str) or not 1 <= len(field) <= limit: raise ValueError('Invalid submission field')
        result[key] = field
    return result
