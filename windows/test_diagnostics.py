import unittest
import tempfile
import json
from pathlib import Path
from unittest.mock import patch
from diagnostics import report

class DiagnosticsTest(unittest.TestCase):
    def test_report(self):
        with tempfile.TemporaryDirectory() as directory:
            with patch.dict('os.environ',{'LOCALAPPDATA':directory}),patch('diagnostics.socket.create_connection',side_effect=OSError()):
                report()
                data=json.loads((Path(directory)/'JarvisUltra'/'diagnostics.json').read_text(encoding='utf-8'))
                self.assertFalse(data['local_ai_port_available'])
                self.assertTrue(data['recommendations'])
if __name__=='__main__':
    unittest.main()
