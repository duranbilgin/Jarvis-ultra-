"""Offline IANA time-zone conversions for the closed city list in world.h."""
from datetime import datetime, time, timedelta, timezone
from zoneinfo import ZoneInfo, ZoneInfoNotFoundError


def offset(minutes):
    hours, rest = divmod(abs(minutes), 60)
    return f'{"+" if minutes >= 0 else "−"}{hours:02d}:{rest:02d}'


class ClockError(ValueError):
    """Local error suitable for showing in the clock panel."""


def instances(request, now=None):
    locations = request['zones']
    minutes = request.get('minutes', -1)
    instant = now or datetime.now(timezone.utc)
    if not 1 <= len(locations) <= 5 or not -1 <= minutes < 1440:
        raise ValueError('Saat isteği geçersiz.')
    try:
        zones = [ZoneInfo(place['zone']) for place in locations]
    except ZoneInfoNotFoundError:
        raise ClockError('Bu saat dilimi cihazda bulunamadı. Saat dilimi verisini güncelle.')
    if minutes >= 0:
        # Interpret "tomorrow" at the origin. Reject DST gaps and overlaps,
        # rather than deciding which occurrence the user meant.
        day = instant.astimezone(zones[0]).date() + timedelta(days=request['shift'])
        h, m = divmod(minutes, 60)
        wall = datetime.combine(day, time(h, m))
        valid = set()
        for fold in (0, 1):
            candidate = wall.replace(tzinfo=zones[0], fold=fold).astimezone(timezone.utc)
            if candidate.astimezone(zones[0]).replace(tzinfo=None) == wall:
                valid.add(candidate)
        if not valid:
            raise ClockError('Yaz saati geçişi nedeniyle ilk şehirde bu saat yok. Başka bir saat seç.')
        if len(valid) > 1:
            raise ClockError('Saatler geri alındığı için ilk şehirde bu saat iki kez yaşanıyor. Başka bir saat seç.')
        instant = valid.pop()
    return [instant.astimezone(zone) for zone in zones]


def resolve(request, now=None):
    try:
        timestamps = instances(request, now)
    except ClockError as err:
        return str(err)
    rows = []
    baseline = None
    for place, local in zip(request['zones'], timestamps):
        minutes = int(local.utcoffset().total_seconds() // 60)
        delta = ''
        if baseline is not None:
            delta = ' · aynı saat' if minutes == baseline else ' · '+offset(minutes - baseline)
        else:
            baseline = minutes
        rows.append(f"{place['city']} · {local:%H:%M} · {local:%d.%m.%Y} · UTC{offset(minutes)}{delta}")
    if len(rows) > 1:
        rows.append('Farklar ilk şehre göredir.')
    return '\n'.join(rows)
