var countriesData = (L.CountrySelect && L.CountrySelect.countries) || {};
var citiesData = (L.CountrySelect && L.CountrySelect.cities) || {};
var overlaysData = (L.CountrySelect && L.CountrySelect.overlays) || {};

class CountrySelect extends L.Control {
	static defaultOptions = {
		position: 'topright',
		title: 'Country',
		exclude: [],
		include: [],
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

		var countries = (Array.isArray(this.options.include) && this.options.include.length > 0)
			? this.options.include
			: this.options.countries;

		var countryKeys = Object.keys(countries).sort();
		for (var i = 0; i < countryKeys.length; i++) {
			var key = countryKeys[i];
			if (this.options.exclude.indexOf(key) === -1) {
				content += '<option class="left" data-icon="' + countries[key].properties['flag'] + '">' + key + '</option>';
			}
		}

		this.select.innerHTML = content;
		this.select.onpointerdown = L.DomEvent.stopPropagation;

		return this.div;
	}

	on(type, handler) {
		if (type === 'change') {
			this.onChange = handler;
			L.DomEvent.on(this.select, 'change', this._onChange, this);
		} else if (type === 'click') {
			this.onClick = handler;
			L.DomEvent.on(this.select, 'click', this.onClick, this);
		} else {
			console.log('CountrySelect - cannot handle ' + type + ' events.');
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

L.countrySelect = function(options) {
	return new L.CountrySelect(options);
};
