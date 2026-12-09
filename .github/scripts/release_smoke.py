import re
import subprocess
import time
import xml.etree.ElementTree as ET

def adb(*args):
    return subprocess.check_output(['adb', *args], text=True, timeout=30)

def find(label):
    for _ in range(5):
        adb('shell', 'uiautomator', 'dump', '/sdcard/shop-ledger-window.xml')
        root = ET.fromstring(adb('shell', 'cat', '/sdcard/shop-ledger-window.xml'))
        for node in root.iter('node'):
            if node.get('text', '').casefold() == label.casefold():
                return node
        time.sleep(1)
    raise AssertionError(f'Missing UI element: {label}')

def tap(label):
    x0, y0, x1, y1 = map(int, re.findall(r'\d+', find(label).attrib['bounds']))
    adb('shell', 'input', 'tap', str((x0 + x1) // 2), str((y0 + y1) // 2))

find('Shop Ledger')
tap('Add product')
find('Opening stock')
tap('Cancel')
tap('Sales')
find('Sales history')
find('Export sales CSV')
print('Released APK opens and its inventory and sales screens respond.')
