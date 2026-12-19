var countriesData = (L.CountrySelect && L.CountrySelect.countries) || {};
var citiesData = (L.CountrySelect && L.CountrySelect.cities) || {};
var overlaysData = (L.CountrySelect && L.CountrySelect.overlays) || {};
var placesData = (L.CountrySelect && L.CountrySelect.places) || [];

class CountrySelect extends L.Control {
	static defaultOptions = {
		position: 'topright',
		title: 'Country',
		countries: countriesData,
	};

	onAdd(map) {
		this.div = L.DomUtil.create('div', 'input-field');
		this.select = L.DomUtil.create('select', 'icons', this.div);
		this.select.setAttribute('id', 'country-select');
		var label = L.DomUtil.create('label', null, this.div);
		label.setAttribute('for', 'country-select');
		label.innerHTML = this.options.title;
		var content = '';

		if (this.options.title.length > 0) {
			content += '<option></option>';
		}

		var countries = this.options.countries;
		var countryKeys = Object.keys(countries).sort();
		for (var i = 0; i < countryKeys.length; i++) {
			var key = countryKeys[i];
			content += '<option class="left" data-icon="' + countries[key].properties['flag'] + '">' + key + '</option>';
		}

		this.select.innerHTML = content;
		this.select.onpointerdown = L.DomEvent.stopPropagation;

		return this.div;
	}

	on(type, handler) {
		if (type === 'change') {
			this.onChange = handler;
			L.DomEvent.on(this.select, 'change', this._onChange, this);
		}
	}

	_onChange(e) {
		var selectedCountry = this.select.options[this.select.selectedIndex].value;
		e.feature = this.options.countries[selectedCountry];
		this.onChange(e);
	}
}

L.CountrySelect = CountrySelect;
L.CountrySelect.countries = countriesData;
L.CountrySelect.cities = citiesData;
L.CountrySelect.overlays = overlaysData;
L.CountrySelect.places = placesData;
