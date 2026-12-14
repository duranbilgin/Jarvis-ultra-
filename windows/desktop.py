"""Primary monitor input, only called within a locally granted viewing session."""
import ctypes
import json
import struct


def parse(raw):
    item = json.loads(raw)
    action = item['action']
    if action in ('click', 'right', 'move'):
        coords = item['x'], item['y']
        if all(type(v) in (float, int) and 0 <= v <= 1 for v in coords):
            return action, coords
    elif action == 'text':
        text = item['value']
        if isinstance(text, str) and 0 < len(text) <= 128 and text.isprintable():
            return action, text
    elif action in ('enter', 'backspace', 'up', 'down'):
        return action, None
    raise ValueError('Invalid input')


def dispatch(raw):
    action, value = parse(raw)
    api = ctypes.windll.user32
    if action in ('click', 'right', 'move'):
        x, y = [round(v * (api.GetSystemMetrics(i)-1)) for i,v in enumerate(value)]
        if not api.SetCursorPos(x, y):
            raise OSError()
        if action != 'move':
            flag = 2 if action == 'click' else 8
            api.mouse_event(flag, 0, 0, 0, 0)
            api.mouse_event(flag*2, 0, 0, 0, 0)
    elif action in ('up', 'down'):
        api.mouse_event(0x800, 0, 0, 120 if action == 'up' else -120, 0)
    else:
        # SendInput accepts UTF-16 code units, independent of the installed keyboard.
        size = 40 if ctypes.sizeof(ctypes.c_void_p) == 8 else 28
        events = bytearray()
        units = struct.iter_unpack('<H', value.encode('utf-16le')) if value else [(0,)]
        for (unit,) in units:
            for release in (0, 2):
                event = bytearray(size)
                struct.pack_into('<I', event, 0, 1)
                struct.pack_into('<HHI', event, 4 if size==28 else 8,
                                 {'enter':13,'backspace':8}.get(action,0), unit,
                                 release | (4 if value else 0))
                events.extend(event)
        count = len(events)//size
        if api.SendInput(count, ctypes.create_string_buffer(bytes(events)), size) != count:
            raise OSError()
