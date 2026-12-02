"""Caracterización de la referencia, no tests de un producto Android.

Se usa el SignalBus REAL de QtCore con QCoreApplication (sin QtGui/Widgets).
No se modifica la suite original ni se sustituyen repositorios, BD o servidor.
"""
import json
import sys
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
from fetch_windows_source import DEST, LOCK, verify


@pytest.fixture(scope='session', autouse=True)
def reference():
    verify(DEST, json.loads(LOCK.read_text()))
    sys.path.insert(0, str(DEST))
    from PySide6.QtCore import QCoreApplication
    app = QCoreApplication.instance() or QCoreApplication([])
    yield app


@pytest.fixture
def system(tmp_path, reference):
    from types import SimpleNamespace
    from app.core.database import Database
    from app.core.migrations import run_migrations
    from app.core.settings import Settings
    from app.signals import SignalBus
    from app.core.services.catalog_service import CatalogService
    from app.core.services.inventory_service import InventoryService
    from app.core.services.sales_service import SalesService
    from app.core.services.customer_service import CustomerService
    from app.core.services.comanda_service import ComandaService
    from app.core.services.waiter_service import WaiterService
    from app.core.services.shopping_service import ShoppingService
    from app.core.services.business_service import BusinessService
    from app.core.services.alerts_service import AlertsService
    from app.core.network.comanda_server import ComandaServer
    from app.core.network.menu_sync import MenuSync

    db = Database(tmp_path / 'pos.db').connect()
    run_migrations(db, log=lambda _: None)
    bus = SignalBus()
    settings = Settings(tmp_path / 'config.json')
    catalog = CatalogService(db, bus)
    inventory = InventoryService(db, bus, settings)
    customers = CustomerService(db, bus, settings)
    sales = SalesService(db, bus, settings, customers)
    comandas = ComandaService(db, bus)
    waiters = WaiterService(db, bus)
    shopping = ShoppingService(db, bus, inventory)
    business = BusinessService(db, bus)
    alerts = AlertsService(db, inventory, settings)
    menu = MenuSync(db, thumbs_dir=tmp_path / 'thumbs', background=False)
    server = ComandaServer(comandas, catalog, bus, settings, customers, waiters, menu)
    s = SimpleNamespace(**locals())
    try:
        yield s
    finally:
        server.stop()
        menu.wait_idle()
        db.close()
