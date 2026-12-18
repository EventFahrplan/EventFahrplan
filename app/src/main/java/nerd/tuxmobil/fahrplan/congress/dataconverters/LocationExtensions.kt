package nerd.tuxmobil.fahrplan.congress.dataconverters

import info.metadude.android.eventfahrplan.database.models.Location as LocationDatabaseModel
import info.metadude.android.eventfahrplan.network.models.Location as LocationNetworkModel
import nerd.tuxmobil.fahrplan.congress.models.Location as LocationAppModel

fun LocationDatabaseModel.toLocationAppModel() = LocationAppModel(
    name = name,
    address = address,
    geolocation = geolocation,
    sameAs = sameAs,
    url = url,
)

fun LocationDatabaseModel.toLocationNetworkModel() = LocationNetworkModel(
    name = name,
    address = address,
    geolocation = geolocation,
    sameAs = sameAs,
    url = url,
)

fun LocationNetworkModel.toLocationDatabaseModel() = LocationDatabaseModel(
    name = name,
    address = address,
    geolocation = geolocation,
    sameAs = sameAs,
    url = url,
)
